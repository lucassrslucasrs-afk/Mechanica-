package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Barra de direcao: leva os comandos do painel ate as rodas e as superficies de controle. Liga-se sozinha a elas e a outras barras. */
public final class SteeringRodBlock extends ConnectedPipeBlock implements VehiclePart {
    private static final double RADIUS = 2.0;
    private static final double MASS_KG = 8.0;

    public SteeringRodBlock(BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof SteeringRodBlock || neighbor.getBlock() instanceof SealedRodBlock || neighbor.getBlock() instanceof CockpitBlock
                || neighbor.getBlock() instanceof VehiclePart part && (part.vehicleBlock(neighbor) != null && (part.vehicleBlock(neighbor).kind() == VehicleBlock.Kind.CONTROL_SURFACE || part.vehicleBlock(neighbor).kind() == VehicleBlock.Kind.RUDDER))
                || neighbor.getBlock() instanceof WheelBlock && neighbor.getValue(WheelBlock.FACING) != side.getOpposite(); // menos pelo lado de fora
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.STEERING_ROD);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
