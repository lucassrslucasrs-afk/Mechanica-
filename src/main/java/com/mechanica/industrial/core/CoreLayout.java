package com.mechanica.industrial.core;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Nucleo energetico montado, como o jogo o reconhece: os blocos encostados no controlador, face a face. Todos os nucleos
 * do mesmo tipo, cada um encostado numa camara; conversores bastantes para a potencia; e o que cada tipo pede.
 *
 * @param parts quantos blocos de cada peca
 * @param kind tipo; nulo sem nucleo ou com tipos misturados
 * @param cores nucleos encostados numa camara
 */
public record CoreLayout(Map<CorePart, Integer> parts, CoreKind kind, int cores, List<Problem> problems) {
    public static final int MAX_BLOCKS = 128;

    public record Problem(Kind kind, CorePart part, int count) {
        public enum Kind {
            MISSING,
            NO_CORE,
            MIXED_CORES,
            /** Nucleo sem camara encostada. */
            LOOSE_CORE,
            SECOND_CONTROLLER,
            TOO_LARGE;

            public String translationKey() {
                return "core.mechanica.problem." + name().toLowerCase(Locale.ROOT);
            }
        }
    }

    public CoreLayout {
        parts = Map.copyOf(parts);
        problems = List.copyOf(problems);
    }

    public int count(CorePart part) {
        return parts.getOrDefault(part, 0);
    }

    public boolean valid() {
        return problems.isEmpty();
    }

    /** Com transmissor, a saida e eletrica. */
    public boolean electric() {
        return count(CorePart.TRANSMITTER) > 0;
    }

    public static CoreLayout empty() {
        return new CoreLayout(Map.of(), null, 0, List.of(new Problem(Problem.Kind.NO_CORE, null, 0)));
    }

    /**
     * @param cells peca numa posicao; vazio se nada; um {@code Optional} com nulo dentro e outro controlador; nulo se nao
     *     carregado
     */
    public static Optional<CoreLayout> scan(GridPos controller, Function<GridPos, Optional<Optional<CorePart>>> cells) {
        Map<GridPos, CorePart> found = new HashMap<>();
        Set<GridPos> seen = new HashSet<>(Set.of(controller));
        ArrayDeque<GridPos> open = new ArrayDeque<>(seen);
        int controllers = 0;
        while (!open.isEmpty()) {
            GridPos p = open.poll();
            for (Face f : Face.values()) {
                GridPos next = p.relative(f);
                if (!seen.add(next)) {
                    continue;
                }
                Optional<Optional<CorePart>> cell = cells.apply(next);
                if (cell == null) {
                    return Optional.empty();
                }
                if (cell.isEmpty()) {
                    continue;
                }
                if (cell.get().isEmpty()) {
                    controllers++;
                    continue;
                }
                found.put(next, cell.get().get());
                if (found.size() > MAX_BLOCKS) {
                    return Optional.of(new CoreLayout(Map.of(), null, 0, List.of(new Problem(Problem.Kind.TOO_LARGE, null, MAX_BLOCKS))));
                }
                open.add(next);
            }
        }
        return Optional.of(check(found, controllers));
    }

    public static CoreLayout check(Map<GridPos, CorePart> found, int controllers) {
        Map<CorePart, Integer> counts = new EnumMap<>(CorePart.class);
        found.values().forEach(p -> counts.merge(p, 1, Integer::sum));
        List<Problem> problems = new ArrayList<>();
        if (controllers > 0) {
            problems.add(new Problem(Problem.Kind.SECOND_CONTROLLER, null, controllers));
        }
        Set<CoreKind> kinds = EnumSet.noneOf(CoreKind.class);
        int cores = 0;
        int loose = 0;
        for (Map.Entry<GridPos, CorePart> e : found.entrySet()) {
            if (e.getValue().core() == null) {
                continue;
            }
            kinds.add(e.getValue().core());
            boolean chambered = false;
            for (Face f : Face.values()) {
                chambered |= found.get(e.getKey().relative(f)) == CorePart.CHAMBER;
            }
            if (chambered) {
                cores++;
            } else {
                loose++;
            }
        }
        CoreKind kind = kinds.size() == 1 ? kinds.iterator().next() : null;
        if (kinds.isEmpty()) {
            problems.add(new Problem(Problem.Kind.NO_CORE, null, 0));
        } else if (kinds.size() > 1) {
            problems.add(new Problem(Problem.Kind.MIXED_CORES, null, kinds.size()));
        }
        if (loose > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_CORE, CorePart.CHAMBER, loose));
        }
        CoreLayout draft = new CoreLayout(counts, kind, cores, List.of());
        if (kind != null) {
            int converters = CorePerformance.convertersNeeded(draft) - counts.getOrDefault(CorePart.CONVERTER, 0);
            if (converters > 0) {
                problems.add(new Problem(Problem.Kind.MISSING, CorePart.CONVERTER, converters));
            }
            if (kind == CoreKind.HYDROGEN && !counts.containsKey(CorePart.FEED)) {
                problems.add(new Problem(Problem.Kind.MISSING, CorePart.FEED, 1));
            }
            if (kind.unstable() && !counts.containsKey(CorePart.SAFETY)) {
                problems.add(new Problem(Problem.Kind.MISSING, CorePart.SAFETY, 1));
            }
        }
        return new CoreLayout(counts, kind, cores, problems);
    }
}
