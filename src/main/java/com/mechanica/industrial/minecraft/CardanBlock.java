package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Corner;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.minecraft.DriveBlocks;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Junta cardan dupla: leva a rotacao para um eixo em angulo reto. Clicar agachado escolhe outra saida. */
public final class CardanBlock extends ShaftPartBlock implements Transmitter {
    public static final MapCodec<CardanBlock> CODEC = simpleCodec(CardanBlock::new);

    /** Para onde o eixo vira, visto da ponta horizontal. */
    public enum Turn implements StringRepresentable {
        UP,
        DOWN,
        SIDE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Uma ponta, sempre horizontal. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Turn> TURN = EnumProperty.create("turn", Turn.class);
    private static final VoxelShape SHAPE = Block.box(3, 3, 3, 13, 13, 13);

    public CardanBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURN, Turn.SIDE));
    }

    @Override
    protected MapCodec<CardanBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURN);
    }

    private static Direction second(BlockState state) {
        return switch (state.getValue(TURN)) {
            case UP -> Direction.UP;
            case DOWN -> Direction.DOWN;
            case SIDE -> state.getValue(FACING).getClockWise();
        };
    }

    /** Estado com estas duas pontas, em qualquer ordem. */
    private BlockState joining(Direction a, Direction b) {
        if (a.getAxis() == Direction.Axis.Y) {
            return joining(b, a);
        }
        if (b.getAxis() == Direction.Axis.Y) {
            return defaultBlockState().setValue(FACING, a).setValue(TURN, b == Direction.UP ? Turn.UP : Turn.DOWN);
        }
        return defaultBlockState().setValue(FACING, a.getClockWise() == b ? a : b).setValue(TURN, Turn.SIDE);
    }

    /** Uma ponta no bloco clicado; a outra num eixo que ja esteja ali ou, sem ele, para onde o jogador olha. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction from = context.getClickedFace().getOpposite();
        List<Direction> sides = Arrays.stream(context.getNearestLookingDirections()).filter(d -> d.getAxis() != from.getAxis()).toList();
        Direction to = sides.stream().filter(d -> hasShaft(context.getLevel(), context.getClickedPos().relative(d), d.getOpposite()))
                .findFirst().orElse(sides.get(0));
        return joining(from, to);
    }

    private static boolean hasShaft(Level level, BlockPos pos, Direction side) {
        return DriveBlocks.hasEnd(level.getBlockState(pos), side)
                || level.getBlockEntity(pos) instanceof ShaftNodeBlockEntity part && part.shaftEnds().contains(LevelStructureView.toFace(side));
    }

    /** Mantem a ponta ligada a um eixo e gira a outra em volta dela. */
    @Override
    protected boolean adjust(BlockState state, Level level, BlockPos pos, Player player) {
        Direction a = state.getValue(FACING);
        Direction b = second(state);
        boolean keepSecond = !hasShaft(level, pos.relative(a), a.getOpposite()) && hasShaft(level, pos.relative(b), b.getOpposite());
        Direction kept = keepSecond ? b : a;
        Direction moved = keepSecond ? a : b;
        level.setBlock(pos, joining(kept, moved.getClockWise(kept.getAxis())), Block.UPDATE_ALL);
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public Set<Face> ends(BlockState state) {
        return EnumSet.of(LevelStructureView.toFace(state.getValue(FACING)), LevelStructureView.toFace(second(state)));
    }

    @Override
    public Map<Face, Transmission> transmissions(BlockState state) {
        Face in = LevelStructureView.toFace(state.getValue(FACING));
        Face out = LevelStructureView.toFace(second(state));
        return Map.of(out, Corner.between(in, out));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmissionBlockEntity(pos, state);
    }
}
