package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngineSpecs;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Motor a combustivel de um bloco. */
public final class FuelEngineBlockEntity extends EngineBlockEntity {
    private static final double INERTIA = 20.0;

    public FuelEngineBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.FUEL_ENGINE.get(), pos, blockState, 1, FuelEngineSpecs.MACHINE, EngineSpec.STANDARD, INERTIA);
    }
}
