package com.mechanica.industrial.combustion;

import com.mechanica.api.network.Axis;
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
 * Motor montado bloco a bloco, como o jogo o reconhece. Nao ha formato fixo: o virabrequim e uma fila reta de blocos, os
 * cilindros encostam nele pelos lados e cada um precisa de um cabecote na ponta. Pelos lados ocupados sai a configuracao:
 * todos do mesmo lado e "em linha" (vertical, invertido ou deitado), dois lados em angulo reto e "em V", dois lados
 * opostos e "contrapostos", tres ou mais e "radial".
 *
 * <p>Tres camadas, como no pedido: a fisica (o que encosta em que, a fila reta, o cabecote na ponta), a funcional (que
 * peca e cada bloco, se o par cilindro-cabecote esta completo) e a logica (configuracao, ignicao, o que falta).
 *
 * @param parts quantos blocos de cada peca
 * @param cylinders cilindros completos: no virabrequim e com cabecote
 * @param banks lados do virabrequim que tem cilindro
 * @param axis eixo do virabrequim; nulo se nao ha virabrequim
 * @param ignition dos cabecotes; nula se nao ha ou se misturados
 * @param coupling onde o acoplamento (o controlador) encosta no virabrequim, a ponta por onde a forca sai; nulo se nao encosta
 * @param problems vazio = pode funcionar
 */
public record EngineLayout(Map<EnginePart, Integer> parts, int cylinders, Set<Face> banks, Axis axis, Ignition ignition, Face coupling, List<Problem> problems) {
    public static final int MAX_BLOCKS = 256;
    public static final int MAX_CYLINDERS = 48;
    /** Cilindros por bloco de virabrequim: dois, como numa biela dupla de motor em V. */
    public static final int CYLINDERS_PER_THROW = 2;
    /** Cilindros por admissao e por escape. */
    public static final int CYLINDERS_PER_MANIFOLD = 4;

    /** O que ha numa posicao: uma peca, ou o controlador (de outro motor ou deste). */
    public record Cell(EnginePart part) {
        public static final Cell CONTROLLER = new Cell(null);
    }

    /** Configuracao reconhecida. */
    public enum Configuration {
        INLINE_VERTICAL, INLINE_INVERTED, INLINE_HORIZONTAL, V, OPPOSED, RADIAL;

        public String translationKey() {
            return "engine.mechanica.layout." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param part peca envolvida, ou nula
     * @param count quantos faltam, sobram ou estao soltos
     */
    public record Problem(Kind kind, EnginePart part, int count) {
        public enum Kind {
            /** Peca obrigatoria que falta. */
            MISSING,
            /** Virabrequim que nao e uma fila reta e continua. */
            CRANK_NOT_STRAIGHT,
            /** Cilindro que nao encosta no virabrequim pelos lados. */
            LOOSE_CYLINDER,
            /** Cilindro sem cabecote na ponta. */
            NO_HEAD,
            /** Cabecote que nao fecha nenhum cilindro. */
            LOOSE_HEAD,
            /** Cabecotes de vela e de injetor no mesmo motor. */
            MIXED_HEADS,
            /** Mais cilindros que o virabrequim aguenta. */
            CRANK_OVERLOADED,
            /** Admissao ou escape que nao toca cabecote. */
            LOOSE_MANIFOLD,
            /** Motor de partida que nao encosta no virabrequim. */
            LOOSE_STARTER,
            /** O controlador nao encosta na ponta do virabrequim, na linha dele. */
            NO_COUPLING,
            SECOND_CONTROLLER,
            TOO_LARGE;

            public String translationKey() {
                return "engine.mechanica.problem." + name().toLowerCase(Locale.ROOT);
            }
        }
    }

    public EngineLayout {
        parts = Map.copyOf(parts);
        banks = banks.isEmpty() ? Set.of() : Set.copyOf(banks);
        problems = List.copyOf(problems);
    }

    public int count(EnginePart part) {
        return parts.getOrDefault(part, 0);
    }

    public boolean valid() {
        return problems.isEmpty();
    }

    /** Sem nenhuma peca. */
    public static EngineLayout empty() {
        return new EngineLayout(Map.of(), 0, Set.of(), null, null, null, List.of(new Problem(Problem.Kind.MISSING, EnginePart.CRANKSHAFT, 1)));
    }

    /** Configuracao pelos lados que tem cilindro; nula sem cilindro. */
    public Configuration configuration() {
        if (banks.isEmpty()) {
            return null;
        }
        if (banks.size() == 1) {
            Face f = banks.iterator().next();
            return f == Face.UP ? Configuration.INLINE_VERTICAL : f == Face.DOWN ? Configuration.INLINE_INVERTED : Configuration.INLINE_HORIZONTAL;
        }
        if (banks.size() == 2) {
            List<Face> two = List.copyOf(banks);
            return two.get(0).opposite() == two.get(1) ? Configuration.OPPOSED : Configuration.V;
        }
        return Configuration.RADIAL;
    }

    /**
     * Procura o motor a partir do controlador, face a face.
     *
     * @param cells o que ha numa posicao; {@code Optional.empty()} se nada; nulo se a posicao nao esta carregada
     * @return vazio se parte do motor nao esta carregada: manter o resultado anterior
     */
    public static Optional<EngineLayout> scan(GridPos controller, Function<GridPos, Optional<Cell>> cells) {
        Map<GridPos, EnginePart> found = new HashMap<>();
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
                Optional<Cell> cell = cells.apply(next);
                if (cell == null) {
                    return Optional.empty();
                }
                if (cell.isEmpty()) {
                    continue;
                }
                if (cell.get().part() == null) {
                    controllers++;
                    continue; // outro controlador: nao passa por ele
                }
                found.put(next, cell.get().part());
                if (found.size() > MAX_BLOCKS) {
                    return Optional.of(new EngineLayout(Map.of(), 0, Set.of(), null, null, null, List.of(new Problem(Problem.Kind.TOO_LARGE, null, MAX_BLOCKS))));
                }
                open.add(next);
            }
        }
        return Optional.of(check(controller, found, controllers));
    }

    /** As tres camadas sobre o que foi achado. Separado da busca para os testes. */
    public static EngineLayout check(GridPos controller, Map<GridPos, EnginePart> found, int controllers) {
        Map<EnginePart, Integer> counts = new EnumMap<>(EnginePart.class);
        found.values().forEach(p -> counts.merge(p, 1, Integer::sum));
        List<Problem> problems = new ArrayList<>();
        if (controllers > 0) {
            problems.add(new Problem(Problem.Kind.SECOND_CONTROLLER, null, controllers));
        }
        // camada fisica: o virabrequim e uma fila reta e continua
        List<GridPos> crank = found.entrySet().stream().filter(e -> e.getValue() == EnginePart.CRANKSHAFT).map(Map.Entry::getKey).toList();
        Axis axis = crank.isEmpty() ? null : straight(crank);
        if (crank.size() == 1) {
            for (Face f : Face.values()) {
                if (controller.relative(f).equals(crank.get(0))) {
                    axis = f.axis(); // um bloco so: o eixo e o do acoplamento
                }
            }
        }
        if (crank.isEmpty()) {
            problems.add(new Problem(Problem.Kind.MISSING, EnginePart.CRANKSHAFT, 1));
        } else if (axis == null) {
            problems.add(new Problem(Problem.Kind.CRANK_NOT_STRAIGHT, EnginePart.CRANKSHAFT, crank.size()));
        }
        Set<GridPos> crankSet = new HashSet<>(crank);
        // camada funcional: cada cilindro no virabrequim, pelo lado, com cabecote na ponta oposta
        Set<Face> banks = EnumSet.noneOf(Face.class);
        Set<GridPos> closedHeads = new HashSet<>();
        Map<GridPos, Integer> perThrow = new HashMap<>();
        int complete = 0;
        int loose = 0;
        int headless = 0;
        for (Map.Entry<GridPos, EnginePart> e : found.entrySet()) {
            if (e.getValue() != EnginePart.CYLINDER) {
                continue;
            }
            Face side = null;
            for (Face f : Face.values()) {
                if ((axis == null || f.axis() != axis) && crankSet.contains(e.getKey().relative(f.opposite()))) {
                    side = f; // o virabrequim fica do lado oposto: o cilindro aponta para f
                    break;
                }
            }
            if (side == null || axis == null) {
                loose++;
                continue;
            }
            GridPos head = e.getKey().relative(side);
            if (!found.getOrDefault(head, EnginePart.CRANKSHAFT).head()) {
                headless++;
                continue;
            }
            closedHeads.add(head);
            banks.add(side);
            perThrow.merge(e.getKey().relative(side.opposite()), 1, Integer::sum);
            complete++;
        }
        if (loose > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_CYLINDER, EnginePart.CYLINDER, loose));
        }
        if (headless > 0) {
            problems.add(new Problem(Problem.Kind.NO_HEAD, EnginePart.CYLINDER, headless));
        }
        long overloaded = perThrow.values().stream().filter(n -> n > CYLINDERS_PER_THROW).count();
        if (overloaded > 0) {
            problems.add(new Problem(Problem.Kind.CRANK_OVERLOADED, EnginePart.CRANKSHAFT, (int) overloaded));
        }
        if (axis != null && complete == 0 && loose == 0 && headless == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, EnginePart.CYLINDER, 1));
        }
        if (complete > MAX_CYLINDERS) {
            problems.add(new Problem(Problem.Kind.TOO_LARGE, EnginePart.CYLINDER, MAX_CYLINDERS));
        }
        int looseHeads = 0;
        for (Map.Entry<GridPos, EnginePart> e : found.entrySet()) {
            if (e.getValue().head() && !closedHeads.contains(e.getKey())) {
                looseHeads++;
            }
        }
        if (looseHeads > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_HEAD, null, looseHeads));
        }
        // camada logica: ignicao pelos cabecotes, coletores, partida, tanque e acoplamento
        boolean spark = closedHeads.stream().anyMatch(h -> found.get(h) == EnginePart.SPARK_HEAD);
        boolean diesel = closedHeads.stream().anyMatch(h -> found.get(h) == EnginePart.DIESEL_HEAD);
        Ignition ignition = spark && diesel ? null : spark ? Ignition.SPARK : diesel ? Ignition.DIESEL : null;
        if (spark && diesel) {
            problems.add(new Problem(Problem.Kind.MIXED_HEADS, null, 0));
        }
        int need = Math.ceilDiv(Math.max(complete, 1), CYLINDERS_PER_MANIFOLD);
        for (EnginePart manifold : List.of(EnginePart.INTAKE, EnginePart.EXHAUST)) {
            int touching = 0;
            int stray = 0;
            for (Map.Entry<GridPos, EnginePart> e : found.entrySet()) {
                if (e.getValue() == manifold) {
                    if (touches(e.getKey(), closedHeads)) {
                        touching++;
                    } else {
                        stray++;
                    }
                }
            }
            if (stray > 0) {
                problems.add(new Problem(Problem.Kind.LOOSE_MANIFOLD, manifold, stray));
            }
            if (complete > 0 && touching < need) {
                problems.add(new Problem(Problem.Kind.MISSING, manifold, need - touching));
            }
        }
        int starters = 0;
        int strayStarters = 0;
        for (Map.Entry<GridPos, EnginePart> e : found.entrySet()) {
            if (e.getValue() == EnginePart.STARTER) {
                if (touches(e.getKey(), crankSet)) {
                    starters++;
                } else {
                    strayStarters++;
                }
            }
        }
        if (strayStarters > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_STARTER, EnginePart.STARTER, strayStarters));
        }
        if (starters == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, EnginePart.STARTER, 1));
        }
        if (counts.getOrDefault(EnginePart.FUEL_TANK, 0) == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, EnginePart.FUEL_TANK, 1));
        }
        Face coupling = null;
        if (axis != null) {
            for (Face f : Face.values()) {
                if (f.axis() == axis && crankSet.contains(controller.relative(f))) {
                    coupling = f;
                }
            }
            if (coupling == null) {
                problems.add(new Problem(Problem.Kind.NO_COUPLING, null, 0));
            }
        }
        return new EngineLayout(counts, complete, banks, axis, ignition, coupling, problems);
    }

    private static boolean touches(GridPos p, Set<GridPos> targets) {
        for (Face f : Face.values()) {
            if (targets.contains(p.relative(f))) {
                return true;
            }
        }
        return false;
    }

    /** Eixo da fila, se todos os blocos estao numa reta sem buraco; nulo se nao. */
    private static Axis straight(List<GridPos> crank) {
        if (crank.size() == 1) {
            return Axis.X; // um bloco so: vale X, a nao ser que o acoplamento diga outro
        }
        GridPos a = crank.get(0);
        for (Axis axis : Axis.values()) {
            boolean line = true;
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            for (GridPos p : crank) {
                if (!sameLine(a, p, axis)) {
                    line = false;
                    break;
                }
                int at = along(p, axis);
                low = Math.min(low, at);
                high = Math.max(high, at);
            }
            if (line && high - low + 1 == crank.size()) {
                return axis;
            }
        }
        return null;
    }

    private static boolean sameLine(GridPos a, GridPos b, Axis axis) {
        return switch (axis) {
            case X -> a.y() == b.y() && a.z() == b.z();
            case Y -> a.x() == b.x() && a.z() == b.z();
            case Z -> a.x() == b.x() && a.y() == b.y();
        };
    }

    private static int along(GridPos p, Axis axis) {
        return switch (axis) {
            case X -> p.x();
            case Y -> p.y();
            case Z -> p.z();
        };
    }
}
