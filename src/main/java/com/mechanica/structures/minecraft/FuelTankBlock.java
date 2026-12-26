package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Tanque de carvao de um veiculo: aumenta a autonomia de todos os motores a bordo. */
public final class FuelTankBlock extends OperableBlock implements FixedMass {
    public static final MapCodec<FuelTankBlock> CODEC = simpleCodec(FuelTankBlock::new);
    /** Quantos carvoes cabem. */
    static final int COALS = 2_304;

    public FuelTankBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<FuelTankBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehicleEngineBlockEntity(ModBlockEntities.FUEL_TANK.get(), pos, state);
    }

    @Override
    public double massKg(BlockState state) {
        return 90.0;
    }
}
