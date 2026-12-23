package com.mechanica.fluid.minecraft;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Peca de tubulacao: diz por quais lados aceita outra. */
interface PipeEnd {
    boolean hasPipeEnd(BlockState state, Direction side);
}
