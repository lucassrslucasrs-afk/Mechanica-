package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.modular.ModuleKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Modulo com uma parte que gira: turbina e transmissao. */
public final class RotorModuleBlock extends ModuleBlock implements EntityBlock {
    public RotorModuleBlock(ModuleKind kind, BlockBehaviour.Properties properties) {
        super(kind, properties);
    }

    public static boolean turns(ModuleKind kind) {
        return kind == ModuleKind.TURBINE || kind == ModuleKind.DRIVE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RotorBlockEntity(pos, state);
    }
}
