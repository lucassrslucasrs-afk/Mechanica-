package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Giroscopio: vira e equilibra uma nave sem empurra-la. Vale em qualquer lugar dela, sem cabo. */
public final class GyroscopeBlock extends Block implements VehiclePart, EntityBlock {
    public GyroscopeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.GYRO);
    }

    @Override
    public double massKg(BlockState state) {
        return 250.0;
    }
}
