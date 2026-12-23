package com.mechanica.structures.minecraft;

import com.mechanica.physics.buoyancy.EnvelopeSpec;
import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Tecido de balao: segura o gas no espaco que fecha. */
public final class EnvelopeBlock extends Block implements VehiclePart {
    private static final VehicleBlock PART = VehicleBlock.of(VehicleBlock.Kind.ENVELOPE);

    public EnvelopeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return PART;
    }

    @Override
    public double massKg(BlockState state) {
        return EnvelopeSpec.CANVAS.skinKgPerBlock();
    }
}
