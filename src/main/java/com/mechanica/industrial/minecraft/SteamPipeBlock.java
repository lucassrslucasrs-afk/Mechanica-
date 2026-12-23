package com.mechanica.industrial.minecraft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Cano de vapor, isolado: so diz quem esta ligado a quem. APROXIMACAO: sem perda de pressao nem de calor no caminho. */
public final class SteamPipeBlock extends ConnectedPipeBlock {
    /** Canos numa linha, no maximo. */
    private static final int MAX_PIPES = 256;

    public SteamPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof SteamPipeBlock || neighbor.getBlock() instanceof SteamPort port && port.hasSteamPort(neighbor, side.getOpposite());
    }

    /** Maquinas ligadas ao bocal de {@code from} neste lado, encostadas ou por canos, das mais perto para as mais longe. */
    static List<BlockPos> machines(Level level, BlockPos from, Direction side, Predicate<Block> wanted) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        reach(level, from, side, wanted, out, seen, open);
        while (!open.isEmpty() && seen.size() <= MAX_PIPES) {
            BlockPos pipe = open.poll();
            BlockState state = level.getBlockState(pipe);
            for (Direction d : Direction.values()) {
                if (state.getValue(SIDES.get(d))) {
                    reach(level, pipe, d, wanted, out, seen, open);
                }
            }
        }
        return out;
    }

    private static void reach(Level level, BlockPos from, Direction side, Predicate<Block> wanted, List<BlockPos> out, Set<BlockPos> seen,
                              ArrayDeque<BlockPos> open) {
        BlockPos next = from.relative(side);
        if (!level.isLoaded(next) || seen.contains(next)) {
            return;
        }
        BlockState state = level.getBlockState(next);
        if (state.getBlock() instanceof SteamPipeBlock) {
            seen.add(next);
            open.add(next);
        } else if (wanted.test(state.getBlock()) && state.getBlock() instanceof SteamPort port && port.hasSteamPort(state, side.getOpposite())) {
            seen.add(next);
            out.add(next);
        }
    }
}
