package com.mechanica.structures.minecraft;

import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carvao e hidrogenio de um veiculo montado. Moram nos dados guardados dos blocos, entao salvar e desmontar os devolvem; blocos com
 * dados ilegiveis ficam de fora e intactos.
 */
final class VehicleStores {
    /** Fracao da energia do carvao que chega ao eixo. */
    private static final double EFFICIENCY = 0.3;

    private final AssembledStructure<BlockSnapshot> structure;
    private final Map<GridPos, Double> tanks;
    private final Map<GridPos, Double> reserves;

    VehicleStores(AssembledStructure<BlockSnapshot> structure) {
        this.structure = structure;
        this.tanks = read(VehicleEngineBlockEntity.FUEL, VehicleEngineBlockEntity::capacity);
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

    /** Queima o que o trabalho pede, um tanque depois do outro. */
    void burn(double shaftJoules) {
        double left = shaftJoules / EFFICIENCY;
        for (Map.Entry<GridPos, Double> e : tanks.entrySet()) {
            double taken = Math.min(left, e.getValue());
            e.setValue(e.getValue() - taken);
            left -= taken;
        }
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
