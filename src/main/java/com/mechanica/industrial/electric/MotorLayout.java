package com.mechanica.industrial.electric;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Motor eletrico montado bloco a bloco, como o jogo o reconhece. O rotor e uma fila reta; os estatores encostam nele pelos
 * lados; as bobinas encostam nos estatores (ate duas cada); a carcaca fecha o campo. O controlador encosta numa ponta do
 * rotor, na linha dele, e a forca sai pelo outro lado do controlador. Saidas extras encostam na outra ponta do rotor, na
 * mesma linha, e dividem a forca com o controlador.
 *
 * @param parts quantos blocos de cada peca
 * @param stators estatores que encostam no rotor
 * @param coils bobinas que valem: encostadas num estator, ate duas por estator
 * @param axis eixo do rotor; nulo se nao ha rotor
 * @param kind de inducao ou sincrono
 * @param coupling lado do controlador onde encosta o rotor; nulo se nao encosta
 * @param outputs saidas extras que valem, com o lado por onde cada uma solta a forca
 * @param problems vazio = pode funcionar
 */
public record MotorLayout(Map<MotorPart, Integer> parts, int stators, int coils, Axis axis, MotorKind kind, Face coupling, Map<GridPos, Face> outputs,
        List<Problem> problems) {
    public static final int MAX_BLOCKS = 256;
    public static final int COILS_PER_STATOR = 2;
    public static final int STATORS_PER_CASING = 4;
    public static final int MAX_OUTPUTS = 2;

    /** O que ha numa posicao: uma peca, uma saida extra, ou um controlador. */
    public record Cell(MotorPart part, boolean output) {
        public static final Cell CONTROLLER = new Cell(null, false);
        public static final Cell OUTPUT = new Cell(null, true);

        public static Cell of(MotorPart part) {
            return new Cell(part, false);
        }
    }

    /**
     * @param part peca envolvida, ou nula
     * @param count quantos faltam, sobram ou estao soltos
     */
    public record Problem(Kind kind, MotorPart part, int count) {
        public enum Kind {
            MISSING,
            ROTOR_NOT_STRAIGHT,
            /** Estator que nao encosta no rotor pelo lado. */
            LOOSE_STATOR,
            /** Bobina sem estator, ou alem de duas por estator. */
            LOOSE_COIL,
            /** Excitatriz ou mancal que nao encosta no rotor. */
            LOOSE_PART,
            /** Saida extra fora da ponta do rotor, ou saidas demais. */
            LOOSE_OUTPUT,
            NO_COUPLING,
            SECOND_CONTROLLER,
            TOO_LARGE;

            public String translationKey() {
                return "motor.mechanica.problem." + name().toLowerCase(Locale.ROOT);
            }
        }
    }

    public MotorLayout {
        parts = Map.copyOf(parts);
        outputs = Map.copyOf(outputs);
        problems = List.copyOf(problems);
    }

    public int count(MotorPart part) {
        return parts.getOrDefault(part, 0);
    }

    public boolean valid() {
        return problems.isEmpty();
    }

    public boolean hasInverter() {
        return count(MotorPart.INVERTER) > 0;
    }

    public static MotorLayout empty() {
        return new MotorLayout(Map.of(), 0, 0, null, MotorKind.INDUCTION, null, Map.of(), List.of(new Problem(Problem.Kind.MISSING, MotorPart.ROTOR, 1)));
    }

    /**
     * Procura o motor a partir do controlador, face a face. As saidas extras entram, mas nao se passa por elas.
     *
     * @param cells o que ha numa posicao; {@code Optional.empty()} se nada; nulo se a posicao nao esta carregada
     * @return vazio se parte do motor nao esta carregada: manter o resultado anterior
     */
    public static Optional<MotorLayout> scan(GridPos controller, Function<GridPos, Optional<Cell>> cells) {
        Map<GridPos, MotorPart> found = new HashMap<>();
        Set<GridPos> outputs = new HashSet<>();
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
                if (cell.get().output()) {
                    outputs.add(next); // a saida liga eixos de fora: nao se anda por ela
                    continue;
                }
                if (cell.get().part() == null) {
                    controllers++;
                    continue;
                }
                found.put(next, cell.get().part());
                if (found.size() > MAX_BLOCKS) {
                    return Optional.of(new MotorLayout(Map.of(), 0, 0, null, MotorKind.INDUCTION, null, Map.of(),
                            List.of(new Problem(Problem.Kind.TOO_LARGE, null, MAX_BLOCKS))));
                }
                open.add(next);
            }
        }
        return Optional.of(check(controller, found, outputs, controllers));
    }

    /** As regras sobre o que foi achado. Separado da busca para os testes. */
    public static MotorLayout check(GridPos controller, Map<GridPos, MotorPart> found, Set<GridPos> outputCells, int controllers) {
        Map<MotorPart, Integer> counts = new EnumMap<>(MotorPart.class);
        found.values().forEach(p -> counts.merge(p, 1, Integer::sum));
        List<Problem> problems = new ArrayList<>();
        if (controllers > 0) {
            problems.add(new Problem(Problem.Kind.SECOND_CONTROLLER, null, controllers));
        }
        List<GridPos> rotor = of(found, MotorPart.ROTOR);
        Axis axis = rotor.isEmpty() ? null : straight(rotor);
        if (rotor.size() == 1) {
            for (Face f : Face.values()) {
                if (controller.relative(f).equals(rotor.get(0))) {
                    axis = f.axis();
                }
            }
        }
        if (rotor.isEmpty()) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.ROTOR, 1));
        } else if (axis == null) {
            problems.add(new Problem(Problem.Kind.ROTOR_NOT_STRAIGHT, MotorPart.ROTOR, rotor.size()));
        }
        Set<GridPos> rotorSet = new HashSet<>(rotor);
        // estatores: pelo lado do rotor
        Set<GridPos> stators = new HashSet<>();
        int looseStators = 0;
        for (GridPos s : of(found, MotorPart.STATOR)) {
            boolean beside = false;
            for (Face f : Face.values()) {
                beside |= axis != null && f.axis() != axis && rotorSet.contains(s.relative(f));
            }
            if (beside) {
                stators.add(s);
            } else {
                looseStators++;
            }
        }
        if (looseStators > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_STATOR, MotorPart.STATOR, looseStators));
        }
        if (axis != null && stators.isEmpty() && looseStators == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.STATOR, 1));
        }
        // bobinas: cada uma no primeiro estator com vaga
        Map<GridPos, Integer> wound = new HashMap<>();
        int coils = 0;
        int looseCoils = 0;
        for (GridPos c : of(found, MotorPart.COIL)) {
            GridPos home = null;
            for (Face f : Face.values()) {
                GridPos s = c.relative(f);
                if (home == null && stators.contains(s) && wound.getOrDefault(s, 0) < COILS_PER_STATOR) {
                    home = s;
                }
            }
            if (home == null) {
                looseCoils++;
            } else {
                wound.merge(home, 1, Integer::sum);
                coils++;
            }
        }
        if (looseCoils > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_COIL, MotorPart.COIL, looseCoils));
        }
        if (!stators.isEmpty() && coils == 0 && looseCoils == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.COIL, 1));
        }
        // carcaca: tocando estator ou bobina
        Set<GridPos> windings = new HashSet<>(stators);
        of(found, MotorPart.COIL).forEach(windings::add);
        int casings = (int) of(found, MotorPart.CASING).stream().filter(c -> touches(c, windings)).count();
        int needCasings = Math.ceilDiv(stators.size(), STATORS_PER_CASING);
        if (casings < needCasings) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.CASING, needCasings - casings));
        }
        // mancal e excitatriz: no rotor
        int bearings = 0;
        int loose = 0;
        for (MotorPart onRotor : List.of(MotorPart.BEARING, MotorPart.EXCITER)) {
            for (GridPos p : of(found, onRotor)) {
                if (touches(p, rotorSet)) {
                    bearings += onRotor == MotorPart.BEARING ? 1 : 0;
                } else {
                    loose++;
                }
            }
        }
        if (loose > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_PART, null, loose));
        }
        if (bearings == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.BEARING, 1));
        }
        if (MotorPerformance.ratedWatts(rotor.size(), coils) > MotorPerformance.STARTER_ABOVE_WATTS && counts.getOrDefault(MotorPart.STARTER, 0) == 0) {
            problems.add(new Problem(Problem.Kind.MISSING, MotorPart.STARTER, 1));
        }
        // acoplamento e saidas extras: nas pontas do rotor, na linha
        Face coupling = null;
        Map<GridPos, Face> outputs = new LinkedHashMap<>();
        int looseOutputs = 0;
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
        for (GridPos o : outputCells.stream().sorted(java.util.Comparator.comparingInt(GridPos::x).thenComparingInt(GridPos::y).thenComparingInt(GridPos::z)).toList()) {
            Face out = null;
            for (Face f : Face.values()) {
                if (axis != null && f.axis() == axis && rotorSet.contains(o.relative(f.opposite()))) {
                    out = f; // o rotor fica atras: a forca sai pela frente
                }
            }
            if (out == null || outputs.size() >= MAX_OUTPUTS) {
                looseOutputs++;
            } else {
                outputs.put(o, out);
            }
        }
        if (looseOutputs > 0) {
            problems.add(new Problem(Problem.Kind.LOOSE_OUTPUT, null, looseOutputs));
        }
        MotorKind kind = counts.getOrDefault(MotorPart.EXCITER, 0) > 0 ? MotorKind.SYNCHRONOUS : MotorKind.INDUCTION;
        return new MotorLayout(counts, stators.size(), coils, axis, kind, coupling, outputs, problems);
    }

    private static List<GridPos> of(Map<GridPos, MotorPart> found, MotorPart part) {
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

    /** Eixo da fila, se todos os blocos estao numa reta sem buraco; nulo se nao. */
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
                if (!sameLine(a, p, axis)) {
                    line = false;
                    break;
                }
                int at = along(p, axis);
                low = Math.min(low, at);
                high = Math.max(high, at);
            }
            if (line && high - low + 1 == row.size()) {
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
