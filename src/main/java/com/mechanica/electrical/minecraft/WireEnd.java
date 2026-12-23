package com.mechanica.electrical.minecraft;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco com contato eletrico. */
public interface WireEnd {
    boolean hasWireEnd(BlockState state, Direction side);
}
