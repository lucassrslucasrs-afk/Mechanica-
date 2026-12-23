package com.mechanica.thermal.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.thermal.grid.HeatGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** A temperatura de um bloco que faz parte da rede de calor, dentro e fora dela. */
final class HeatCell {
    private static final String KELVIN = "kelvin";
    private static final double MAX_KELVIN = 1.0e4;

    private final HeatGrid.Cell cell;
    private double kelvin;

    HeatCell(HeatGrid.Cell cell, double kelvin) {
        this.cell = cell;
        this.kelvin = kelvin;
    }

    void join(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            LevelHeat.get(server).add(pos, cell, kelvin);
        }
    }

    void leave(Level level, BlockPos pos) {
        kelvin = kelvin(level, pos);
        if (level instanceof ServerLevel server) {
            LevelHeat.get(server).remove(pos);
        }
    }

    double kelvin(Level level, BlockPos pos) {
        double now = level instanceof ServerLevel server ? LevelHeat.get(server).kelvin(pos) : Double.NaN;
        return Double.isNaN(now) ? kelvin : now;
    }

    void save(CompoundTag tag, Level level, BlockPos pos) {
        tag.putDouble(KELVIN, kelvin(level, pos));
    }

    void load(CompoundTag tag) throws DataCorruptionException {
        kelvin = Validate.inRange(tag.getDouble(KELVIN), 1.0, MAX_KELVIN, KELVIN);
    }
}
