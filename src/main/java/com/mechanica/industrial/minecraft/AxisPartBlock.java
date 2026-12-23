package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Peca atravessada por um eixo reto. */
public abstract class AxisPartBlock extends ShaftPartBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    protected AxisPartBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    /** Verdadeiro se, posta na lateral de outra peca, fica com o eixo na mesma direcao. */
    protected boolean followsNeighbor() {
        return false;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockState behind = context.getLevel().getBlockState(context.getClickedPos().relative(face.getOpposite()));
        boolean follow = followsNeighbor() && behind.getBlock() instanceof AxisPartBlock part && part.followsNeighbor();
        return defaultBlockState().setValue(AXIS, follow ? behind.getValue(AXIS) : face.getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean quarter = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return !quarter || axis == Direction.Axis.Y ? state
                : state.setValue(AXIS, axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    static Set<Face> axisEnds(BlockState state) {
        return switch (state.getValue(AXIS)) {
            case X -> EnumSet.of(Face.WEST, Face.EAST);
            case Y -> EnumSet.of(Face.DOWN, Face.UP);
            case Z -> EnumSet.of(Face.NORTH, Face.SOUTH);
        };
    }

    static Axis axis(BlockState state) {
        return axisEnds(state).iterator().next().axis();
    }
}
