package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Maquina de processamento mecanico; o tipo define o processo. */
public final class ProcessingBlock extends MachineBlock {
    private final ProcessKind kind;
    private final MapCodec<ProcessingBlock> codec;

    public ProcessingBlock(ProcessKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new ProcessingBlock(kind, p));
    }

    public ProcessKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<ProcessingBlock> codec() {
        return codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProcessingBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.PROCESSING.get(), MachineBlockEntity::serverTick);
    }
}
