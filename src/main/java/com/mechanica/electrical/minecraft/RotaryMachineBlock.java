package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.minecraft.ShaftPartBlock;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Gerador e motor: eixo atras, contato eletrico nos outros lados. */
abstract class RotaryMachineBlock extends ShaftPartBlock implements WireEnd {
    /** Lado da frente. */
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected RotaryMachineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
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
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side != state.getValue(FACING).getOpposite();
    }

    @Override
    protected Component details(ShaftNodeBlockEntity part) {
        return part instanceof RotaryMachineBlockEntity machine ? machine.describe() : null;
    }
}
