package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** So existe para o rotor poder ser desenhado; quem manda no giro e o nucleo. */
public final class RotorBlockEntity extends BlockEntity {
    public RotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROTOR.get(), pos, state);
    }
}
