package com.mechanica.electrical.minecraft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cabo de sinal: leva um sinal de redstone (ou a leitura de um sensor ou comparador) pelo caminho todo sem perder forca. Toda
 * a fila de cabos encostados tem o sinal mais forte que chega nela, e o entrega a tudo que encosta nela. Recebe de alavancas,
 * botoes, tochas, comparadores, sensores e blocos energizados; nao de po de redstone, que ele mesmo alimenta.
 */
public final class SignalCableBlock extends Block {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Direction.class);
    /** Maior fila que um sinal percorre. */
    static final int MAX_CABLES = 512;
    private static final double RADIUS = 1.6;

    static {
        for (Direction d : Direction.values()) {
            SIDES.put(d, BooleanProperty.create(d.getSerializedName()));
        }
    }

    /** Enquanto a fila se mede, ela nao da sinal: sem isso ela se alimentaria sozinha. */
    private static boolean measuring;
    private static boolean busy;
    private final Map<BlockState, VoxelShape> shapes;

    public SignalCableBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState bare = stateDefinition.any().setValue(POWER, 0);
        for (BooleanProperty side : SIDES.values()) {
            bare = bare.setValue(side, false);
        }
        registerDefaultState(bare);
        shapes = getShapeForEachState(state -> com.mechanica.industrial.minecraft.ConnectedPipeBlock.shape(side -> state.getValue(SIDES.get(side)), RADIUS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
        SIDES.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    private static boolean joins(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState there = level.getBlockState(pos.relative(side));
        return there.getBlock() instanceof SignalCableBlock || there.isSignalSource() || there.hasAnalogOutputSignal()
                || there.getBlock() instanceof net.minecraft.world.level.block.RedstoneLampBlock || there.getBlock() instanceof net.minecraft.world.level.block.piston.PistonBaseBlock
                || there.getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
    }

    private static BlockState fitted(BlockState state, LevelAccessor level, BlockPos pos) {
        BlockState out = state;
        for (Direction d : Direction.values()) {
            out = out.setValue(SIDES.get(d), joins(level, pos, d));
        }
        return out;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return fitted(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(SIDES.get(side), joins(level, pos, side));
    }

    // ---------- sinal ----------

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Da o sinal a tudo em volta, menos a outros cabos de sinal (que ja tem o mesmo). */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (measuring) {
            return 0;
        }
        return level.getBlockState(pos.relative(direction.getOpposite())).getBlock() instanceof SignalCableBlock ? 0 : state.getValue(POWER);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) && !level.isClientSide) {
            refresh(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        super.onRemove(state, level, pos, newState, moved);
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            for (Direction d : Direction.values()) {
                if (level.getBlockState(pos.relative(d)).getBlock() instanceof SignalCableBlock) {
                    refresh(level, pos.relative(d));
                }
            }
            level.updateNeighborsAt(pos, this);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && !busy) {
            refresh(level, pos);
        }
    }

    /** A fila toda que encosta neste cabo. */
    static List<BlockPos> run(Level level, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(start);
        while (!todo.isEmpty() && out.size() < MAX_CABLES) {
            BlockPos p = todo.poll();
            out.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.contains(n) && level.isLoaded(n) && level.getBlockState(n).getBlock() instanceof SignalCableBlock) {
                    seen.add(n);
                    todo.add(n);
                }
            }
        }
        return out;
    }

    /** Mede o sinal mais forte que chega na fila e o poe nela toda. */
    static void refresh(Level level, BlockPos start) {
        if (!(level.getBlockState(start).getBlock() instanceof SignalCableBlock)) {
            return;
        }
        List<BlockPos> cables = run(level, start);
        int strongest = 0;
        measuring = true;
        try {
            for (BlockPos p : cables) {
                for (Direction d : Direction.values()) {
                    BlockState there = level.getBlockState(p.relative(d));
                    if (there.getBlock() instanceof net.minecraft.world.level.block.RedStoneWireBlock) {
                        continue; // o po de redstone que o cabo alimenta o alimentaria de volta, e ele nunca mais apagaria
                    }
                    strongest = Math.max(strongest, level.getSignal(p.relative(d), d));
                    if (there.hasAnalogOutputSignal()) {
                        strongest = Math.max(strongest, there.getAnalogOutputSignal(level, p.relative(d))); // le sensores e comparadores direto
                    }
                }
                if (strongest >= 15) {
                    break;
                }
            }
        } finally {
            measuring = false;
        }
        busy = true;
        try {
            for (BlockPos p : cables) {
                BlockState s = level.getBlockState(p);
                if (s.getValue(POWER) != strongest) {
                    level.setBlock(p, s.setValue(POWER, strongest), Block.UPDATE_CLIENTS);
                    level.updateNeighborsAt(p, s.getBlock());
                }
            }
        } finally {
            busy = false;
        }
    }
}
