package com.mechanica.automation.minecraft;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sinal de redstone que chega a um atuador. So a MUDANCA vale como comando: assim o redstone, a mao e um controlador
 * podem comandar o mesmo atuador, e vale o ultimo que mandou.
 */
public final class RedstoneInput {
    private static final String SIGNAL = "signal";
    private int last;

    /** Sinal que chega por um lado. Como no repetidor do jogo, um fio encostado conta mesmo sem apontar para ca. */
    static int strength(Level level, BlockPos pos, Direction side) {
        BlockPos from = pos.relative(side);
        BlockState neighbor = level.getBlockState(from);
        int wire = neighbor.is(Blocks.REDSTONE_WIRE) ? neighbor.getValue(RedStoneWireBlock.POWER) : 0;
        return Math.max(wire, level.getSignal(from, side));
    }

    /** Sinal novo, ou vazio se nao mudou. */
    public OptionalInt poll(Level level, BlockPos pos) {
        int now = level.getBestNeighborSignal(pos);
        if (now == last) {
            return OptionalInt.empty();
        }
        last = now;
        return OptionalInt.of(now);
    }

    /** Guardado para que recarregar o mundo nao conte como mudanca. */
    public void save(CompoundTag tag) {
        tag.putInt(SIGNAL, last);
    }

    public void load(CompoundTag tag) {
        last = tag.getInt(SIGNAL);
    }
}
