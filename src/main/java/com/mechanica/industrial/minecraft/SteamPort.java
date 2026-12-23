package com.mechanica.industrial.minecraft;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Bloco com bocal de vapor. */
interface SteamPort {
    boolean hasSteamPort(BlockState state, Direction side);
}
