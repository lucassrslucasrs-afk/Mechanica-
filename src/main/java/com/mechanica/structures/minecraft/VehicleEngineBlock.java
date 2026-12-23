package com.mechanica.structures.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import com.mechanica.structures.vehicle.VehicleBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Motor de veiculo a carvao. Clicar com carvao abastece. */
public final class VehicleEngineBlock extends OperableBlock implements VehiclePart {
    public static final MapCodec<VehicleEngineBlock> CODEC = simpleCodec(VehicleEngineBlock::new);
    /** Frente. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final double MASS_KG = 150.0;

    public VehicleEngineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<VehicleEngineBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VehicleEngineBlockEntity(pos, state);
    }

    @Override
    public VehicleBlock vehicleBlock(BlockState state) {
        return VehicleBlock.of(VehicleBlock.Kind.ENGINE);
    }

    @Override
    public double massKg(BlockState state) {
        return MASS_KG;
    }
}
