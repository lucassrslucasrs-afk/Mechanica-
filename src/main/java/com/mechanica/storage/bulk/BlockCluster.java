package com.mechanica.storage.bulk;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** Blocos encostados uns nos outros a partir de um ponto. */
public final class BlockCluster {
    private BlockCluster() {}

    /**
     * Tira a segunda metade de blocos que dividem um inventario so, como o bau duplo: senao tudo contaria em dobro.
     *
     * @param partner outra metade de um bloco; nulo se ele e inteiro
     */
    public static List<GridPos> withoutSecondHalves(List<GridPos> blocks, UnaryOperator<GridPos> partner) {
        Set<GridPos> skipped = new HashSet<>();
        List<GridPos> out = new ArrayList<>();
        for (GridPos p : blocks) {
            if (!skipped.contains(p)) {
                out.add(p);
                GridPos other = partner.apply(p);
                if (other != null) {
                    skipped.add(other);
                }
            }
        }
        return out;
    }

    /** Do mais perto ao mais longe, sem o proprio ponto de partida; para em {@code max} blocos. */
    public static List<GridPos> around(GridPos start, Predicate<GridPos> member, int max) {
        List<GridPos> found = new ArrayList<>();
        Set<GridPos> seen = new HashSet<>(Set.of(start));
        Queue<GridPos> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty() && found.size() < max) {
            GridPos p = open.remove();
            for (Face f : Face.values()) {
                GridPos next = p.relative(f);
                if (found.size() < max && seen.add(next) && member.test(next)) {
                    found.add(next);
                    open.add(next);
                }
            }
        }
        return found;
    }
}
