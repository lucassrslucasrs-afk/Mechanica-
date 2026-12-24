package com.mechanica.structures.minecraft;

import net.minecraft.world.level.block.state.BlockState;

/** Bloco oco ou de tecido, cuja massa nao sai do material. */
public interface FixedMass {
    double massKg(BlockState state);
}
