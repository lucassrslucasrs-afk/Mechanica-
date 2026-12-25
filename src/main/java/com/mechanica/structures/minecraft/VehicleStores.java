package com.mechanica.structures.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.physics.units.Temperature;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineCooling;
import com.mechanica.structures.vehicle.EngineHealth;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.structures.vehicle.VehicleState;
import java.util.EnumSet;
import java.util.HashMap;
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

    private final AssembledStructure<BlockSnapshot> structure;
    private final Map<GridPos, Double> tanks;
    private final Map<GridPos, Double> reserves;
    private final VehicleBatteries electric;
    /** So os a carvao. */
    private final Map<GridPos, EngineSize> engines = new LinkedHashMap<>();
    private final Map<GridPos, EngineHealth> health = new LinkedHashMap<>();
    /** W/K que os radiadores a bordo levam de cada motor. */
    private final Map<GridPos, Double> cooling;
    /** Gasto medio dos ultimos segundos (W); zero com os motores parados. */
    private double rate;

    VehicleStores(AssembledStructure<BlockSnapshot> structure) {
        this.structure = structure;
        Map<GridPos, Double> radiators = new HashMap<>();
        Map<GridPos, EngineSize> motors = new LinkedHashMap<>();
        structure.parts().forEach((pos, p) -> {
            EngineSize size = VehicleBlocks.engine(p.block().state());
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
        this.electric = new VehicleBatteries(structure, motors);
        this.cooling = EngineCooling.share(engines, radiators);
        this.tanks = read(VehicleEngineBlockEntity.FUEL, VehicleEngineBlockEntity::capacity);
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

    /** Potencia que os motores conseguem dar agora (W). */
    double availableWatts(double seconds) {
        return coalWatts() + electric.availableWatts(seconds);
    }

    /** Quentes ou gastos, dao menos (W). */
    private double coalWatts() {
        return !hasFuel() ? 0.0 : engines.entrySet().stream().mapToDouble(e -> e.getValue().watts() * health.get(e.getKey()).power()).sum();
    }

    /** Temperatura do motor mais quente (°C); NaN se nenhum esquenta. */
    double hottestCelsius() {
        return engines.entrySet().stream().filter(e -> e.getValue().needsCare()).mapToDouble(e -> Temperature.kelvinToCelsius(health.get(e.getKey()).kelvin())).max().orElse(Double.NaN);
    }

    Set<VehicleState.Warning> warnings() {
        EnumSet<VehicleState.Warning> out = EnumSet.noneOf(VehicleState.Warning.class);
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

    boolean hasFuel() {
        return sum(tanks) > 0.0;
    }

    /** De 0 a 1; NaN sem tanque. */
    double fuelFraction() {
        return tanks.isEmpty() ? Double.NaN : sum(tanks) / tanks.keySet().stream().mapToDouble(p -> VehicleEngineBlockEntity.capacity(structure.parts().get(p).block().state())).sum();
    }

    double gasKg() {
        return sum(reserves);
    }

    /** Quanto o tanque dura neste ritmo (min); NaN parado. */
    double fuelMinutes() {
        return rate > 0.0 ? sum(tanks) / rate / MINUTE : Double.NaN;
    }

    /** Motores desligados nao gastam, e esfriam. */
    void rest(double seconds) {
        rate = 0.0;
        health.forEach((pos, h) -> h.step(-1.0, cooling.get(pos), ambient(), seconds));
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
        if (coal > 0.0) {
            burn(shaftWatts * share, seconds);
        } else {
            rate = 0.0;
            health.forEach((pos, h) -> h.step(-1.0, cooling.get(pos), ambient(), seconds));
        }
        electric.run(shaftWatts * (1.0 - share), brakingWatts, ambient(), seconds);
    }

    /** Queima um tanque depois do outro. Todos os motores a carvao repartem o esforco por igual. */
    private void burn(double shaftWatts, double seconds) {
        double installed = engines.values().stream().mapToDouble(EngineSize::watts).sum();
        double load = installed > 0.0 ? Math.min(1.0, shaftWatts / installed) : 0.0;
        double wanted = health.values().stream().mapToDouble(h -> h.fuelWatts(load)).sum();
        health.forEach((pos, h) -> h.step(load, cooling.get(pos), ambient(), seconds));
        rate = rate == 0.0 ? wanted : rate + (wanted - rate) * Math.min(1.0, SMOOTHING * seconds);
        double left = wanted * seconds;
        for (Map.Entry<GridPos, Double> e : tanks.entrySet()) {
            double taken = Math.min(left, e.getValue());
            e.setValue(e.getValue() - taken);
            left -= taken;
        }
    }

    /**
     * Abastece um motor com o carvao da mao.
     *
     * @return falso se ali nao ha tanque ou o item nao serve
     */
    boolean refuel(GridPos pos, ItemStack stack, Player player) {
        Double now = tanks.get(pos);
        if (now == null || !VehicleEngineBlock.works(structure.parts().get(pos).block().state())) {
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
        return tanks.getOrDefault(pos, 0.0) / VehicleEngineBlockEntity.capacity(structure.parts().get(pos).block().state());
    }

    /**
     * Escreve nos blocos.
     *
     * @param gasKg tudo que ha a bordo, nos envelopes e na reserva; negativo = nao mexer
     * @return blocos que mudaram de aparencia
     */
    List<GridPos> save(double gasKg) {
        write(VehicleEngineBlockEntity.FUEL, tanks);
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

    private void write(String key, Map<GridPos, Double> stores) {
        stores.forEach((pos, value) -> {
            BlockSnapshot old = structure.parts().get(pos).block();
            if (old.data().getDouble(key) != value) {
                CompoundTag data = old.data().copy();
                data.putDouble(key, value);
                structure.update(pos, new BlockSnapshot(old.state(), data));
            }
        });
    }
}
