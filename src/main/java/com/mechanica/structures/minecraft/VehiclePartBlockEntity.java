package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Nao guarda nada: existe para o jogo desenhar a peca que se mexe. */
public final class VehiclePartBlockEntity extends BlockEntity {
    public VehiclePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_PART.get(), pos, state);
    }
}
