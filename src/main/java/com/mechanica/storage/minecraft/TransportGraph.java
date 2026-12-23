package com.mechanica.storage.minecraft;

import com.mechanica.storage.supply.RouteSearch;
import com.mechanica.storage.transport.Side;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Rede de transportadores do mundo, vista como um grafo. Um posto de abastecimento e sempre fim de linha. */
final class TransportGraph {
    private TransportGraph() {}

    /** Tudo o que se alcanca a partir de um bloco, com a distancia. */
    static Map<GridPos, Integer> reachable(Level level, BlockPos start) {
        return RouteSearch.distances(LevelStructureView.toGridPos(start), p -> next(level, p));
    }

    static Map<GridPos, Side> bestExits(Level level, TransportBlockEntity fork) {
        Map<Side, GridPos> exits = new EnumMap<>(Side.class);
        for (Side side : fork.kind().reach(fork.continues())) {
            BlockPos target = neighbor(level, fork, side);
            if (target != null) {
                exits.put(side, LevelStructureView.toGridPos(target));
            }
        }
        return RouteSearch.bestExits(exits, p -> next(level, p));
    }

    private static List<GridPos> next(Level level, GridPos p) {
        List<GridPos> out = new ArrayList<>();
        BlockPos pos = ItemHandoff.toBlockPos(p);
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TransportBlockEntity belt) {
            for (Side side : belt.kind().reach(belt.continues())) {
                BlockPos target = neighbor(level, belt, side);
                if (target != null) {
                    out.add(LevelStructureView.toGridPos(target));
                }
            }
        }
        return out;
    }

    /** Bloco que receberia um pacote por esta saida, ou nulo. */
    private static BlockPos neighbor(Level level, TransportBlockEntity belt, Side side) {
        Direction toward = ItemHandoff.direction(belt.facing(), side);
        BlockPos target = belt.getBlockPos().relative(toward);
        if (!level.isLoaded(target)) {
            return null;
        }
        boolean open = level.getBlockEntity(target) instanceof TransportBlockEntity other
                ? other.kind().entry(ItemHandoff.side(other.facing(), toward.getOpposite())) != TransportKind.REFUSED
                : level.getBlockEntity(target) instanceof SupplyPostBlockEntity;
        return open ? target : null;
    }
}
