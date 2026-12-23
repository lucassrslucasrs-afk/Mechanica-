package com.mechanica.structures.minecraft;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Armacao leve de veiculo. */
public final class VehicleFrameBlock extends Block implements FixedMass {
    private static final double MASS_KG = 25.0;

    public VehicleFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
