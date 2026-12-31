package com.mechanica.industrial.turbine;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Turbina ou maquina a vapor montada, como o jogo a reconhece. O rotor e uma fila reta e o controlador encosta numa ponta,
 * na linha dele. Pas ou pistoes encostam no rotor pelos lados. A alimentacao (vapor, agua ou combustao) decide o tipo.
 *
 * @param blocks posicao de cada peca achada (para o mundo saber onde ligar canos e olhar a agua)
 * @param kind nulo enquanto nao da para dizer o tipo
 * @param working pas ou pistoes que valem
 * @param stages blocos de rotor com pas ou pistoes: estagios de expansao
 * @param coupling lado do controlador onde encosta o rotor
 */
public record TurbineLayout(Map<GridPos, TurbinePart> blocks, TurbineKind kind, Axis axis, Face coupling, int working, int stages, List<Problem> problems) {
    public static final int MAX_BLOCKS = 256;
    public static final int BLADES_PER_ROTOR = 4;
    public static final int PISTONS_PER_ROTOR = 2;
    public static final int PER_SUPPORT = 4;

    public record Problem(Kind kind, TurbinePart part, int count) {
        public enum Kind {
            MISSING,
            /** Nem vapor, nem agua, nem combustao. */
            NO_FEED,
            ROTOR_NOT_STRAIGHT,
            /** Pas ou pistoes que nao encostam no rotor pelo lado, ou alem do limite por bloco. */
            LOOSE_WORKING,
            /** Pas e pistoes juntos, ou duas alimentacoes diferentes. */
            MIXED,
            /** Pistoes sem vapor. */
            WRONG_FEED,
            NO_COUPLING,
            SECOND_CONTROLLER,
            TOO_LARGE;

            public String translationKey() {
                return "turbine.mechanica.problem." + name().toLowerCase(Locale.ROOT);
            }
        }
    }

    public TurbineLayout {
        blocks = Map.copyOf(blocks);
        problems = List.copyOf(problems);
    }

    public int count(TurbinePart part) {
        return (int) blocks.values().stream().filter(p -> p == part).count();
    }

    public List<GridPos> where(TurbinePart part) {
        return blocks.entrySet().stream().filter(e -> e.getValue() == part).map(Map.Entry::getKey).toList();
    }

    public boolean valid() {
        return problems.isEmpty();
    }

    public static TurbineLayout empty() {
        return new TurbineLayout(Map.of(), null, null, null, 0, 0, List.of(new Problem(Problem.Kind.MISSING, TurbinePart.ROTOR, 1)));
    }

    /**
     * @param cells peca numa posicao; {@code Optional.empty()} se nada; um {@code Optional} com nulo dentro e outro
     *     controlador; nulo se nao carregado
     * @return vazio se parte da maquina nao esta carregada
     */
    public static Optional<TurbineLayout> scan(GridPos controller, Function<GridPos, Optional<Optional<TurbinePart>>> cells) {
        Map<GridPos, TurbinePart> found = new HashMap<>();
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
                Optional<Optional<TurbinePart>> cell = cells.apply(next);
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
                    return Optional.of(new TurbineLayout(Map.of(), null, null, null, 0, 0, List.of(new Problem(Problem.Kind.TOO_LARGE, null, MAX_BLOCKS))));
                }
                open.add(next);
            }
        }
        return Optional.of(check(controller, found, controllers));
    }

    public static TurbineLayout check(GridPos controller, Map<GridPos, TurbinePart> found, int controllers) {
        Map<TurbinePart, Integer> counts = new EnumMap<>(TurbinePart.class);
        found.values().forEach(p -> counts.merge(p, 1, Integer::sum));
        List<Problem> problems = new ArrayList<>();
        if (controllers > 0) {
            problems.add(new Problem(Problem.Kind.SECOND_CONTROLLER, null, controllers));
        }
        List<GridPos> rotor = of(found, TurbinePart.ROTOR);
        Axis axis = rotor.isEmpty() ? null : straight(rotor);
        if (rotor.size() == 1) {
            for (Face f : Face.values()) {
                if (controller.relative(f).equals(rotor.get(0))) {
                    axis = f.axis();
                }
            }
        }
        if (rotor.isEmpty()) {
            problems.add(new Problem(Problem.Kind.MISSING, TurbinePart.ROTOR, 1));
        } else if (axis == null) {
            problems.add(new Problem(Problem.Kind.ROTOR_NOT_STRAIGHT, TurbinePart.ROTOR, rotor.size()));
        }
        // alimentacao: uma so
        List<TurbinePart> feeds = java.util.Arrays.stream(TurbinePart.values()).filter(p -> p.role() == TurbinePart.Role.FEED && counts.containsKey(p)).toList();
        boolean blades = counts.containsKey(TurbinePart.BLADES);
        boolean pistons = counts.containsKey(TurbinePart.PISTON);
        if (feeds.size() > 1 || (blades && pistons)) {
            problems.add(new Problem(Problem.Kind.MIXED, null, 0));
        }
        TurbinePart workingPart = pistons && !blades ? TurbinePart.PISTON : TurbinePart.BLADES;
        TurbineKind kind = feeds.size() == 1 ? TurbineKind.of(feeds.get(0), workingPart) : null;
        if (feeds.isEmpty()) {
            problems.add(new Problem(Problem.Kind.NO_FEED, null, 0));
        } else if (feeds.size() == 1 && kind == null) {
            problems.add(new Problem(Problem.Kind.WRONG_FEED, feeds.get(0), 0));
        }
        // pas ou pistoes pelo lado do rotor
        Set<GridPos> rotorSet = new HashSet<>(rotor);
        int limit = workingPart == TurbinePart.PISTON ? PISTONS_PER_ROTOR : BLADES_PER_ROTOR;
        Map<GridPos, Integer> perRotor = new HashMap<>();
        Set<GridPos> working = new HashSet<>();
        int loose = 0;
        for (GridPos w : of(found, workingPart)) {
            GridPos home = null;
            for (Face f : Face.values()) {
                GridPos r = w.relative(f);
                if (home == null && axis != null && f.axis() != axis && rotorSet.contains(r) && perRotor.getOrDefault(r, 0) < limit) {
                    home = r;
                }
            }
            if (home == null) {
                loose++;
            } else {
                perRotor.merge(home, 1, Integer::sum);
                working.add(w);
            }
        }
        if (loose > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_WORKING, workingPart, loose));
        }
        if (working.isEmpty() && loose == 0 && axis != null) {
            problems.add(new Problem(Problem.Kind.MISSING, workingPart, 1));
        }
        // apoio: carcaca para pas, distribuidor para pistoes, tocando os que valem
        TurbinePart support = workingPart == TurbinePart.PISTON ? TurbinePart.DISTRIBUTOR : TurbinePart.CASING;
        int supports = (int) of(found, support).stream().filter(s -> touches(s, working)).count();
        int needed = Math.ceilDiv(working.size(), PER_SUPPORT);
        if (supports < needed) {
            problems.add(new Problem(Problem.Kind.MISSING, support, needed - supports));
        }
        if (kind != null && kind.steam() && !counts.containsKey(TurbinePart.REGULATOR)) {
            problems.add(new Problem(Problem.Kind.MISSING, TurbinePart.REGULATOR, 1));
        }
        Face coupling = null;
        if (axis != null) {
            for (Face f : Face.values()) {
                if (f.axis() == axis && rotorSet.contains(controller.relative(f))) {
                    coupling = f;
                }
            }
            if (coupling == null) {
                problems.add(new Problem(Problem.Kind.NO_COUPLING, null, 0));
            }
        }
        return new TurbineLayout(found, kind, axis, coupling, working.size(), perRotor.size(), problems);
    }

    private static List<GridPos> of(Map<GridPos, TurbinePart> found, TurbinePart part) {
        return found.entrySet().stream().filter(e -> e.getValue() == part).map(Map.Entry::getKey).toList();
    }

    private static boolean touches(GridPos p, Set<GridPos> targets) {
        for (Face f : Face.values()) {
            if (targets.contains(p.relative(f))) {
                return true;
            }
        }
        return false;
    }

    private static Axis straight(List<GridPos> row) {
        if (row.size() == 1) {
            return Axis.X;
        }
        GridPos a = row.get(0);
        for (Axis axis : Axis.values()) {
            boolean line = true;
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            for (GridPos p : row) {
                boolean same = switch (axis) {
                    case X -> a.y() == p.y() && a.z() == p.z();
                    case Y -> a.x() == p.x() && a.z() == p.z();
                    case Z -> a.x() == p.x() && a.y() == p.y();
                };
                if (!same) {
                    line = false;
                    break;
                }
                int at = switch (axis) {
                    case X -> p.x();
                    case Y -> p.y();
                    case Z -> p.z();
                };
                low = Math.min(low, at);
                high = Math.max(high, at);
            }
            if (line && high - low + 1 == row.size()) {
                return axis;
            }
        }
        return null;
    }
}
