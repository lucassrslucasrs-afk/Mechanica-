package com.mechanica.industrial.minecraft;

import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Motor a combustivel. */
public final class FuelEngineBlock extends LitMachineBlock {
    public static final MapCodec<FuelEngineBlock> CODEC = simpleCodec(FuelEngineBlock::new);

    public FuelEngineBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected Vec3 chimney() {
        return new Vec3(4.5 / 16.0, 1.0, 3.5 / 16.0);
    }

    @Override
    protected MapCodec<FuelEngineBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelEngineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FUEL_ENGINE.get(), MachineBlockEntity::serverTick);
    }
}
