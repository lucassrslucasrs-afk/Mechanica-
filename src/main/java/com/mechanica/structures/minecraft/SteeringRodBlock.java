package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.industrial.minecraft.DifferentialBlock;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.structures.vehicle.HydraulicPart;
import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Barra de direcao: leva os comandos do painel ate as rodas e as superficies de controle. Liga-se sozinha a elas e a outras barras. O
 * terminal faz o mesmo e, encostado numa roda, a deixa apontar para o centro da curva.
 */
public final class SteeringRodBlock extends ConnectedPipeBlock implements VehiclePart {
    private static final double RADIUS = 2.0;
    private static final double MASS_KG = 8.0;

    private final boolean end;

    public SteeringRodBlock(boolean end, BlockBehaviour.Properties properties) {
        super(properties, RADIUS);
        this.end = end;
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof SteeringRodBlock || neighbor.getBlock() instanceof SealedRodBlock || neighbor.getBlock() instanceof SteeringBoxBlock
                || neighbor.getBlock() instanceof SteeringShaftBlock && neighbor.getValue(SteeringShaftBlock.AXIS) == side.getAxis() || neighbor.getBlock() instanceof CockpitBlock || neighbor.getBlock() instanceof JointBlock
                || neighbor.getBlock() instanceof HydraulicBlock h && (h.part() == HydraulicPart.DISTRIBUTOR || h.part().steers())
                || neighbor.getBlock() instanceof DifferentialBlock d && d.kind() == Differential.TRACK && side.getAxis().isVertical()
                || neighbor.getBlock() instanceof VehiclePart part && (part.vehicleBlock(neighbor) != null && (part.vehicleBlock(neighbor).kind() == VehicleBlock.Kind.CONTROL_SURFACE || part.vehicleBlock(neighbor).kind() == VehicleBlock.Kind.RUDDER))
                || neighbor.getBlock() instanceof WheelBlock && neighbor.getValue(WheelBlock.FACING) != side.getOpposite(); // menos pelo lado de fora
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(end ? VehicleBlock.Kind.TIE_ROD : VehicleBlock.Kind.STEERING_ROD);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
