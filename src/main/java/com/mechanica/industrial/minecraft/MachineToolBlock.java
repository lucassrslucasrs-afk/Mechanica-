package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Maquina de fabricacao; o tipo define a operacao. */
public final class MachineToolBlock extends MachineBlock {
    private final MachineTool kind;
    private final MapCodec<MachineToolBlock> codec;

    public MachineToolBlock(MachineTool kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new MachineToolBlock(kind, p));
    }

    public MachineTool kind() {
        return kind;
    }

    @Override
    protected MapCodec<MachineToolBlock> codec() {
        return codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineToolBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.MACHINE_TOOL.get(), MachineBlockEntity::serverTick);
    }
}
