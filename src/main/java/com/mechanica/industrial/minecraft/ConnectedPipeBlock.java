package com.mechanica.industrial.minecraft;

import com.mechanica.world.access.AccessControl;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cano que estica um braco para cada vizinho com que se liga. */
public abstract class ConnectedPipeBlock extends Block {
    public static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Map.of(
            Direction.DOWN, BlockStateProperties.DOWN, Direction.UP, BlockStateProperties.UP, Direction.NORTH, BlockStateProperties.NORTH,
            Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST, Direction.EAST, BlockStateProperties.EAST));
    private static final VoxelShape CORE = Block.box(4.5, 4.5, 4.5, 11.5, 11.5, 11.5);
    private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Map.of(
            Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11), Direction.UP, Block.box(5, 11, 5, 11, 16, 11),
            Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5), Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16),
            Direction.WEST, Block.box(0, 5, 5, 5, 11, 11), Direction.EAST, Block.box(11, 5, 5, 16, 11, 11)));

    private final Map<BlockState, VoxelShape> shapes;

    protected ConnectedPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState bare = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) {
            bare = bare.setValue(side, false);
        }
        registerDefaultState(bare);
        shapes = getShapeForEachState(ConnectedPipeBlock::shape);
    }

    private static VoxelShape shape(BlockState state) {
        VoxelShape out = CORE;
        for (Map.Entry<Direction, VoxelShape> arm : ARMS.entrySet()) {
            out = state.getValue(SIDES.get(arm.getKey())) ? Shapes.or(out, arm.getValue()) : out;
        }
        return out;
    }

    /** Verdadeiro se ha com o que se ligar neste lado. */
    protected abstract boolean connects(LevelAccessor level, BlockPos pos, Direction side);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState out = defaultBlockState();
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(d), connects(context.getLevel(), context.getClickedPos(), d));
        }
        return out;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(SIDES.get(side), connects(level, pos, side));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(rotation.rotate(d)), state.getValue(SIDES.get(d)));
        }
        return out;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        AccessControl.claim(level, pos, placer);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }
}
