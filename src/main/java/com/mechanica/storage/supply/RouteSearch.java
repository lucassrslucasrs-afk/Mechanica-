package com.mechanica.storage.supply;

import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.Function;

/** Caminhos pelos transportadores, seguindo o sentido de cada um. */
public final class RouteSearch {
    /** Blocos que uma busca alcanca: limita o custo em redes enormes. */
    public static final int MAX_BLOCKS = 1024;

    private RouteSearch() {}

    /** Distancia de cada bloco alcancavel, do mais perto ao mais longe; a origem vale 0. */
    public static Map<GridPos, Integer> distances(GridPos start, Function<GridPos, List<GridPos>> next) {
        Map<GridPos, Integer> found = new LinkedHashMap<>(Map.of(start, 0));
        Queue<GridPos> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            GridPos p = open.remove();
            for (GridPos n : next.apply(p)) {
                if (found.size() >= MAX_BLOCKS) {
                    return found;
                }
                if (found.putIfAbsent(n, found.get(p) + 1) == null) {
                    open.add(n);
                }
            }
        }
        return found;
    }

    /**
     * Melhor saida de um desvio para cada destino.
     *
     * @param <E> saida
     * @param exits primeiro bloco de cada saida
     */
    public static <E> Map<GridPos, E> bestExits(Map<E, GridPos> exits, Function<GridPos, List<GridPos>> next) {
        Map<GridPos, E> best = new LinkedHashMap<>();
        Map<GridPos, Integer> length = new LinkedHashMap<>();
        exits.forEach((exit, first) -> distances(first, next).forEach((target, d) -> {
            if (d < length.getOrDefault(target, Integer.MAX_VALUE)) {
                length.put(target, d);
                best.put(target, exit);
            }
        }));
        return best;
    }
}
