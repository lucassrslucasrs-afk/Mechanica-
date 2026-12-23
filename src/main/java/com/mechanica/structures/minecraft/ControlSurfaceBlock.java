package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Superficie movel: o lugar dela no veiculo decide se e aileron, profundor ou leme. */
public final class ControlSurfaceBlock extends AirfoilBlock implements EntityBlock {
    public static final MapCodec<ControlSurfaceBlock> CODEC = simpleCodec(ControlSurfaceBlock::new);

    public ControlSurfaceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ControlSurfaceBlock> codec() {
        return CODEC;
    }

    @Override
    protected VehicleBlock.Kind kind() {
        return VehicleBlock.Kind.CONTROL_SURFACE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehiclePartBlockEntity(pos, state);
    }
}
