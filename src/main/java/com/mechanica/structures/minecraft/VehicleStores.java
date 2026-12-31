package com.mechanica.structures.minecraft;

import com.mechanica.electrical.minecraft.ReactorBlockEntity;
import com.mechanica.electrical.minecraft.ReactorBlock;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.physics.units.Temperature;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineCooling;
import com.mechanica.structures.vehicle.EngineHealth;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleState;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carvao e hidrogenio de um veiculo montado. Moram nos dados guardados dos blocos, entao salvar e desmontar os devolvem; blocos com
 * dados ilegiveis ficam de fora e intactos.
 */
final class VehicleStores {
    /** Quanto o ritmo mostrado segue o de agora, por segundo. */
    static final double SMOOTHING = 0.5;
    static final double MINUTE = 60.0;
    /** Giro de um grupo gerador com toda a forca (rad/s). */
    private static final double GENERATOR_OMEGA = 40.0;

    private final AssembledStructure<BlockSnapshot> structure;
    private final Map<GridPos, Double> tanks;
    /** Combustivel guardado no controlador de cada motor montado (J): galoes, celulas, cilindros. */
    private final Map<GridPos, Double> own;
    private final Map<GridPos, Double> reserves;
    /** Combustivel de cada reator de plasma (J). */
    private final Map<GridPos, Double> reactors;
    private final VehicleBatteries electric;
    /** So os a carvao. */
    private final Map<GridPos, EngineSize> engines = new LinkedHashMap<>();
    private final Map<GridPos, EngineHealth> health = new LinkedHashMap<>();
    /** W/K que os radiadores a bordo levam de cada motor. */
    private final Map<GridPos, Double> cooling;
    /** Motores a carvao que so giram geradores. */
    private final List<GeneratorSet> sets;
    /** Os que nao movem rodas nem helices, inclusive os de cima. */
    private final Set<GridPos> idle;
    /** Quanto cada grupo gerador trabalha, de 0 a 1; negativo parado. */
    private final Map<GeneratorSet, Double> generating = new IdentityHashMap<>();
    /** Gasto medio dos ultimos segundos (W); zero com os motores parados. */
    private double rate;
    /** Falso com o veiculo todo debaixo da agua: carvao nao queima. */
    private boolean air = true;

    VehicleStores(AssembledStructure<BlockSnapshot> structure) {
        this.structure = structure;
        Map<GridPos, Double> radiators = new HashMap<>();
        Map<GridPos, EngineSize> motors = new LinkedHashMap<>();
        structure.parts().forEach((pos, p) -> {
            EngineSize size = VehicleBlocks.engine(p.block());
            if (size != null && size.electric()) {
                motors.put(pos, size);
            } else if (size != null) {
                engines.put(pos, size);
                health.put(pos, health(size, p.block().data()));
            }
            if (RadiatorBlock.cooling(p.block().state()) > 0.0) {
                radiators.put(pos, RadiatorBlock.cooling(p.block().state()));
            }
        });
        Map<GridPos, EngineSize> turning = new LinkedHashMap<>(engines); // um jato empurra sozinho: nao gira nada
        turning.values().removeIf(EngineSize::jet);
        GeneratorSet.Found found = GeneratorSet.find(structure, turning, motors);
        this.sets = found.sets();
        this.idle = found.loose();
        Map<GridPos, EngineSize> generators = new LinkedHashMap<>();
        sets.forEach(s -> s.generators().forEach(p -> generators.put(p, motors.remove(p))));
        this.reactors = read(ReactorBlockEntity.FUEL, state -> state.getBlock() instanceof ReactorBlock ? ReactorBlockEntity.CAPACITY : -1.0);
        reactors.keySet().forEach(p -> generators.put(p, EngineSize.REACTOR));
        this.electric = new VehicleBatteries(structure, motors, generators, this::shaftWatts);
        this.cooling = EngineCooling.share(engines, radiators);
        this.tanks = read(VehicleEngineBlockEntity.FUEL, VehicleEngineBlockEntity::capacity);
        this.own = new LinkedHashMap<>();
        structure.parts().forEach((pos, part) -> {
            CompoundTag data = part.block().data();
            if (BuiltVehicleEngine.read(data) != null && data.contains(BuiltVehicleEngine.FUEL_FULL, Tag.TAG_DOUBLE) && data.getDouble(BuiltVehicleEngine.FUEL_FULL) > 0.0) {
                own.put(pos, Math.clamp(data.getDouble(BuiltVehicleEngine.FUEL), 0.0, data.getDouble(BuiltVehicleEngine.FUEL_FULL)));
            }
        });
        this.reserves = read(CockpitBlockEntity.GAS, state -> CockpitBlockEntity.CAPACITY);
    }

    private static EngineHealth health(EngineSize size, CompoundTag data) {
        double kelvin = data == null || !data.contains(AssembledEngineBlockEntity.KELVIN) ? ambient() : data.getDouble(AssembledEngineBlockEntity.KELVIN);
        double wear = data == null ? 0.0 : data.getDouble(AssembledEngineBlockEntity.WEAR);
        return EngineHealth.valid(kelvin, wear) ? new EngineHealth(size, kelvin, wear) : new EngineHealth(size, ambient(), 0.0);
    }

    private static double ambient() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    VehicleBatteries electric() {
        return electric;
    }

    /** Potencia dos motores que precisam de partida (W): sem carvao, num hibrido, nem tenta. */
    double crankWatts() {
        boolean coal = !engines.isEmpty() && (hasFuel() || !electric.hasMotors());
        return coal ? engines.values().stream().mapToDouble(EngineSize::watts).sum() : 0.0;
    }

    /** Potencia que os motores conseguem dar agora (W). Um grupo gerador liga mesmo sem ter o que mover. */
    double availableWatts(double seconds) {
        double turning = sets.stream().anyMatch(s -> watts(s.engines()) > 0.0) ? 1.0 : 0.0;
        return Math.max(turning, coalWatts() + electric.availableWatts(seconds));
    }

    /** Quentes ou gastos, dao menos (W). */
    private double coalWatts() {
        return watts(engines.keySet().stream().filter(p -> !idle.contains(p)).toList());
    }

    private double watts(Collection<GridPos> some) {
        return !hasFuel() ? 0.0 : some.stream().mapToDouble(p -> engines.get(p).watts() * health.get(p).power()).sum();
    }

    /** O que chega ao eixo deste gerador (W): os do mesmo grupo repartem conforme o tamanho. */
    private double shaftWatts(GridPos generator) {
        if (reactors.containsKey(generator)) {
            return reactors.get(generator) > 0.0 ? EngineSize.REACTOR.watts() : 0.0;
        }
        for (GeneratorSet s : sets) {
            if (s.generators().contains(generator)) {
                double all = s.generators().stream().mapToDouble(p -> VehicleBlocks.engine(structure.parts().get(p).block()).watts()).sum();
                return watts(s.engines()) * VehicleBlocks.engine(structure.parts().get(generator).block()).watts() / all;
            }
        }
        return 0.0;
    }

    /** Giro das pecas dos grupos geradores (rad/s), para desenhar. */
    Map<GridPos, Double> generatorShafts() {
        Map<GridPos, Double> out = new HashMap<>();
        generating.forEach((set, load) -> set.turns().forEach((p, turn) -> out.put(p, load < 0.0 ? 0.0 : GENERATOR_OMEGA * (0.5 + 0.5 * load) * turn)));
        return out;
    }

    /** Temperatura do motor mais quente (°C); NaN se nenhum esquenta. */
    double hottestCelsius() {
        return engines.entrySet().stream().filter(e -> e.getValue().needsCare()).mapToDouble(e -> Temperature.kelvinToCelsius(health.get(e.getKey()).kelvin())).max().orElse(Double.NaN);
    }

    Set<VehicleState.Warning> warnings() {
        EnumSet<VehicleState.Warning> out = EnumSet.noneOf(VehicleState.Warning.class);
        if (!air && !engines.isEmpty()) {
            out.add(VehicleState.Warning.NO_AIR);
        }
        if (health.values().stream().anyMatch(EngineHealth::hot)) {
            out.add(VehicleState.Warning.HOT_ENGINE);
        }
        if (health.values().stream().anyMatch(h -> h.wear() >= EngineHealth.WORN)) {
            out.add(VehicleState.Warning.WORN_ENGINE);
        }
        return out;
    }

    /** Onde estao os motores quentes demais. */
    List<GridPos> hotEngines() {
        return health.entrySet().stream().filter(e -> e.getValue().hot()).map(Map.Entry::getKey).toList();
    }

    private Map<GridPos, Double> read(String key, ToDoubleFunction<BlockState> capacity) {
        Map<GridPos, Double> out = new LinkedHashMap<>();
        structure.parts().forEach((pos, part) -> {
            CompoundTag data = part.block().data();
            if (data != null && data.contains(key, Tag.TAG_DOUBLE)) {
                double value = data.getDouble(key);
                if (value >= 0.0 && value <= capacity.applyAsDouble(part.block().state())) {
                    out.put(pos, value);
                }
            }
        });
        return out;
    }

    private static double sum(Map<GridPos, Double> stores) {
        return stores.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    void setAir(boolean now) {
        air = now;
    }

    /** Tem carvao e ar para queima-lo. */
    boolean hasFuel() {
        return air && sum(tanks) + sum(own) > 0.0;
    }

    /** De 0 a 1; NaN sem tanque. */
    double fuelFraction() {
        if (tanks.isEmpty() && own.isEmpty()) {
            return reactors.isEmpty() ? Double.NaN : sum(reactors) / (reactors.size() * ReactorBlockEntity.CAPACITY);
        }
        double room = tanks.keySet().stream().mapToDouble(p -> VehicleEngineBlockEntity.capacity(structure.parts().get(p).block().state())).sum()
                + own.keySet().stream().mapToDouble(this::ownCapacity).sum();
        return room > 0.0 ? (sum(tanks) + sum(own)) / room : 0.0;
    }

    double gasKg() {
        return sum(reserves);
    }

    /** Quanto o tanque dura neste ritmo (min); NaN parado. */
    double fuelMinutes() {
        return rate > 0.0 ? (tanks.isEmpty() && own.isEmpty() ? sum(reactors) : sum(tanks) + sum(own)) / rate / MINUTE : Double.NaN;
    }

    /** Motores desligados nao gastam, e esfriam. */
    void rest(double seconds) {
        cool(seconds);
        electric.rest(ambient(), seconds);
    }

    /**
     * Gasta o que o trabalho pediu. Num hibrido, carvao e bateria repartem conforme o que cada um consegue dar.
     *
     * @param brakingWatts energia que os freios estao tirando do veiculo
     */
    void work(double shaftWatts, double brakingWatts, double seconds) {
        double coal = coalWatts();
        double both = availableWatts(seconds);
        double share = both > 0.0 ? coal / both : 0.0;
        Map<GridPos, Double> taken = electric.run(shaftWatts * (1.0 - share), brakingWatts, ambient(), seconds);
        double drawn = 0.0;
        for (Map.Entry<GridPos, Double> e : reactors.entrySet()) {
            double used = taken.getOrDefault(e.getKey(), 0.0);
            drawn += used;
            e.setValue(Math.max(0.0, e.getValue() - used * seconds));
        }
        if (!hasFuel()) {
            double before = rate;
            cool(seconds);
            rate = drawn == 0.0 || !tanks.isEmpty() || !own.isEmpty() ? 0.0 : before == 0.0 ? drawn : before + (drawn - before) * Math.min(1.0, SMOOTHING * seconds);
            return;
        }
        double installed = engines.entrySet().stream().filter(e -> !idle.contains(e.getKey())).mapToDouble(e -> e.getValue().watts()).sum();
        double load = installed > 0.0 ? Math.min(1.0, shaftWatts * share / installed) : 0.0;
        Map<GridPos, Double> loads = new HashMap<>();
        engines.keySet().forEach(p -> loads.put(p, idle.contains(p) ? 0.0 : load));
        for (GeneratorSet s : sets) {
            double most = s.engines().stream().mapToDouble(p -> engines.get(p).watts()).sum();
            double part = Math.min(1.0, s.generators().stream().mapToDouble(p -> taken.getOrDefault(p, 0.0)).sum() / most);
            s.engines().forEach(p -> loads.put(p, part));
            generating.put(s, part);
        }
        burn(loads, seconds);
    }

    /** Motores a carvao parados. */
    private void cool(double seconds) {
        rate = 0.0;
        health.forEach((pos, h) -> h.step(-1.0, cooling.get(pos), ambient(), seconds));
        sets.forEach(s -> generating.put(s, -1.0));
    }

    /** Queima um tanque depois do outro. @param loads esforco de cada motor, de 0 a 1 */
    private void burn(Map<GridPos, Double> loads, double seconds) {
        double wanted = health.entrySet().stream().mapToDouble(e -> e.getValue().fuelWatts(loads.get(e.getKey()))).sum();
        health.forEach((pos, h) -> h.step(loads.get(pos), cooling.get(pos), ambient(), seconds));
        rate = rate == 0.0 ? wanted : rate + (wanted - rate) * Math.min(1.0, SMOOTHING * seconds);
        double left = wanted * seconds;
        for (Map.Entry<GridPos, Double> e : own.entrySet()) { // primeiro o que esta nos controladores
            double taken = Math.min(left, e.getValue());
            e.setValue(e.getValue() - taken);
            left -= taken;
        }
        for (Map.Entry<GridPos, Double> e : tanks.entrySet()) {
            double taken = Math.min(left, e.getValue());
            e.setValue(e.getValue() - taken);
            left -= taken;
        }
    }

    /**
     * Abastece um motor ou reator com o que esta na mao.
     *
     * @return falso se ali nao ha tanque ou o item nao serve
     */
    boolean refuel(GridPos pos, ItemStack stack, Player player) {
        if (reactors.containsKey(pos)) {
            double got = ReactorBlockEntity.pour(reactors.get(pos), stack, player);
            if (Double.isNaN(got)) {
                return false;
            }
            reactors.merge(pos, got, Double::sum);
            write(ReactorBlockEntity.FUEL, reactors);
            return true;
        }
        Double now = tanks.get(pos);
        if (now == null || VehicleEngineBlockEntity.capacity(structure.parts().get(pos).block().state()) == 0.0) {
            return false;
        }
        double added = VehicleEngineBlockEntity.pour(structure.parts().get(pos).block().state(), now, stack, player);
        if (Double.isNaN(added)) {
            return false;
        }
        tanks.put(pos, now + added);
        write(VehicleEngineBlockEntity.FUEL, tanks);
        return true;
    }

    /** De 0 a 1, de um motor so. */
    double fuelFraction(GridPos pos) {
        if (reactors.containsKey(pos)) {
            return reactors.get(pos) / ReactorBlockEntity.CAPACITY;
        }
        if (own.containsKey(pos)) {
            return own.get(pos) / ownCapacity(pos);
        }
        return tanks.getOrDefault(pos, 0.0) / VehicleEngineBlockEntity.capacity(structure.parts().get(pos).block().state());
    }

    /** Quanto havia no controlador ao montar (J). */
    private double ownCapacity(GridPos pos) {
        return structure.parts().get(pos).block().data().getDouble(BuiltVehicleEngine.FUEL_FULL);
    }

    /**
     * Escreve nos blocos.
     *
     * @param gasKg tudo que ha a bordo, nos envelopes e na reserva; negativo = nao mexer
     * @return blocos que mudaram de aparencia
     */
    List<GridPos> save(double gasKg) {
        write(VehicleEngineBlockEntity.FUEL, tanks);
        write(BuiltVehicleEngine.FUEL, own);
        write(ReactorBlockEntity.FUEL, reactors);
        Map<GridPos, Double> kelvin = new HashMap<>();
        Map<GridPos, Double> wear = new HashMap<>();
        engines.forEach((pos, size) -> {
            if (size.needsCare() && structure.parts().get(pos).block().data() != null) {
                kelvin.put(pos, health.get(pos).kelvin());
                wear.put(pos, health.get(pos).wear());
            }
        });
        write(AssembledEngineBlockEntity.KELVIN, kelvin);
        write(AssembledEngineBlockEntity.WEAR, wear);
        if (gasKg >= 0.0) {
            double left = gasKg;
            for (Map.Entry<GridPos, Double> e : reserves.entrySet()) {
                e.setValue(Math.min(left, CockpitBlockEntity.CAPACITY));
                left -= e.getValue();
            }
            write(CockpitBlockEntity.GAS, reserves);
        }
        return electric.save();
    }

    void write(String key, Map<GridPos, Double> stores) {
        stores.forEach((pos, value) -> {
            BlockSnapshot old = structure.parts().get(pos).block();
            if (old.data() != null && old.data().getDouble(key) != value) {
                CompoundTag data = old.data().copy();
                data.putDouble(key, value);
                structure.update(pos, new BlockSnapshot(old.state(), data));
            }
        });
    }
}
