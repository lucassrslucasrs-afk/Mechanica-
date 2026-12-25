package com.mechanica.structures.minecraft;

import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private static final double SMOOTHING = 0.5;
    private static final double MINUTE = 60.0;

    private final AssembledStructure<BlockSnapshot> structure;
    private final Map<GridPos, Double> tanks;
    private final Map<GridPos, Double> reserves;
    private final List<EngineSize> engines = new ArrayList<>();
    /** Gasto medio dos ultimos segundos (W); zero com os motores parados. */
    private double rate;

    VehicleStores(AssembledStructure<BlockSnapshot> structure) {
        this.structure = structure;
        structure.parts().values().forEach(p -> {
            if (p.block().state().getBlock() instanceof VehicleEngineBlock engine) {
                engines.add(engine.size());
            }
        });
        this.tanks = read(VehicleEngineBlockEntity.FUEL, VehicleEngineBlockEntity::capacity);
        structure.parts().forEach((pos, p) -> { // um motor que nunca recebeu carvao nao guarda numero nenhum
            if (p.block().state().getBlock() instanceof VehicleEngineBlock && p.block().data() != null && !p.block().data().contains(VehicleEngineBlockEntity.FUEL)) {
                tanks.put(pos, 0.0);
            }
        });
        this.reserves = read(CockpitBlockEntity.GAS, state -> CockpitBlockEntity.CAPACITY);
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

    /** Motores desligados nao gastam. */
    void rest() {
        rate = 0.0;
    }

    /** Queima o que o trabalho pede, um tanque depois do outro. Todos os motores repartem o esforco por igual. */
    void burn(double shaftWatts, double seconds) {
        double installed = engines.stream().mapToDouble(EngineSize::watts).sum();
        double load = installed > 0.0 ? Math.min(1.0, shaftWatts / installed) : 0.0;
        double wanted = engines.stream().mapToDouble(e -> e.fuelWatts(load)).sum();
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
        if (now == null) {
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

    /** Escreve nos blocos. @param gasKg tudo que ha a bordo, nos envelopes e na reserva; negativo = nao mexer */
    void save(double gasKg) {
        write(VehicleEngineBlockEntity.FUEL, tanks);
        if (gasKg >= 0.0) {
            double left = gasKg;
            for (Map.Entry<GridPos, Double> e : reserves.entrySet()) {
                e.setValue(Math.min(left, CockpitBlockEntity.CAPACITY));
                left -= e.getValue();
            }
            write(CockpitBlockEntity.GAS, reserves);
        }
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
