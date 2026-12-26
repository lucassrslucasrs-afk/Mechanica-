package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Compressor: com o motor do veiculo ligado, enche as bolsas da suspensao a ar. Vale em qualquer lugar dele, e guarda a pressao. */
public final class AirCompressorBlock extends Block implements VehiclePart, EntityBlock {
    private static final double MASS_KG = 120.0;

    public AirCompressorBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.COMPRESSOR);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
