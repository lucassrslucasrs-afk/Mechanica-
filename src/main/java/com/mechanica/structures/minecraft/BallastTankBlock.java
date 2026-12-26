package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Tanque de lastro: enche de agua para o submarino descer e se esvazia para ele subir. Serve tambem de parede do casco. */
public final class BallastTankBlock extends Block implements VehiclePart, Watertight {
    public BallastTankBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.BALLAST);
    }

    /** Vazio. */
    @Override
    public double massKg(BlockState state) {
        return 60.0;
    }
}
