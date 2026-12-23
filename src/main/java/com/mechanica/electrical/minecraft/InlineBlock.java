package com.mechanica.electrical.minecraft;

import com.mechanica.industrial.minecraft.OperableBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Peca no meio de um cabo: entra por um lado e sai pelo outro. */
abstract class InlineBlock extends OperableBlock implements WireEnd {
    /** Lado da saida. */
    static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Contato fechado; no transformador, verdadeiro = eleva a tensao. */
    static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;

    protected InlineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ENABLED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ENABLED);
    }

    /** A saida fica para longe do bloco clicado. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public boolean hasWireEnd(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(FACING).getAxis();
    }
}
