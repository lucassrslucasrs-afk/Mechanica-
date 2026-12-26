package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Barra vedada: leva a direcao atraves de um casco fechado sem deixar a agua entrar. */
public final class SealedRodBlock extends Block implements VehiclePart, Watertight {
    public SealedRodBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.STEERING_ROD);
    }

    @Override
    public double massKg(BlockState state) {
        return 22.0;
    }
}
