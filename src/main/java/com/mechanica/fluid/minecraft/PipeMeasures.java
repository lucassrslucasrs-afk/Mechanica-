package com.mechanica.fluid.minecraft;

import com.mechanica.api.sensor.Quantity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Leituras de uma peca de tubulacao. */
final class PipeMeasures {
    private PipeMeasures() {}

    static Map<Quantity, Double> of(Level level, BlockPos pos) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        if (level instanceof ServerLevel server) {
            out.put(Quantity.FLUID_FLOW, LevelPipes.get(server).flow(pos));
        }
        return out;
    }
}
