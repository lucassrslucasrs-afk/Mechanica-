package com.mechanica.industrial.modular;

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
 * Conjunto de modulos ligados a um nucleo, em qualquer formato, e o que ha de errado com ele.
 *
 * @param counts quantidade de cada modulo
 * @param problems vazio = pode funcionar
 */
public record ModularLayout(Map<ModuleKind, Integer> counts, List<Problem> problems) {
    /** Modulos por maquina, no maximo. */
    public static final int MAX_MODULES = 128;
    /** Modulos que cada estrutura sustenta. */
    public static final int LOAD_PER_CASING = 3;

    /** Conteudo de uma posicao: um modulo, ou outro nucleo. */
    public record Cell(ModuleKind module) {
        public static final Cell CONTROLLER = new Cell(null);
    }

    /**
     * @param module modulo envolvido, ou nulo
     * @param count quantos faltam, sobram ou estao soltos
     */
    public record Problem(Kind kind, ModuleKind module, int count) {
        public enum Kind {
            MISSING,
            INCOMPATIBLE,
            /** Modulos demais para as estruturas. */
            OVERLOADED_FRAME,
            /** Modulos que nao encostam em estrutura nem no nucleo. */
            UNSUPPORTED,
            /** Dois nucleos na mesma maquina. */
            SECOND_CONTROLLER,
            TOO_LARGE;

            public String translationKey() {
                return "machine.mechanica.modular." + name().toLowerCase(Locale.ROOT);
            }
        }
    }

    public ModularLayout {
        counts = Map.copyOf(counts);
        problems = List.copyOf(problems);
    }

    /** Sem nenhum modulo. */
    public static ModularLayout empty(ModularBlueprint blueprint) {
        return check(blueprint, Map.of(), new GridPos(0, 0, 0), 0, false);
    }

    public int count(ModuleKind kind) {
        return counts.getOrDefault(kind, 0);
    }

    public boolean valid() {
        return problems.isEmpty();
    }

    /**
     * Procura os modulos ligados ao nucleo, face a face.
     *
     * @param cells o que ha numa posicao; {@code Optional.empty()} se nada que interesse; nulo se a posicao nao esta carregada
     * @return vazio se parte da maquina nao esta carregada: manter o resultado anterior
     */
    public static Optional<ModularLayout> scan(ModularBlueprint blueprint, GridPos controller, Function<GridPos, Optional<Cell>> cells) {
        Map<GridPos, ModuleKind> found = new HashMap<>();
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
                if (cell.get().module() == null) {
                    controllers++; // nao passa por ele: os modulos do outro lado sao dele
                    continue;
                }
                if (found.size() == MAX_MODULES) {
                    return Optional.of(check(blueprint, found, controller, controllers, true));
                }
                found.put(next, cell.get().module());
                open.add(next);
            }
        }
        return Optional.of(check(blueprint, found, controller, controllers, false));
    }

    private static ModularLayout check(ModularBlueprint blueprint, Map<GridPos, ModuleKind> found, GridPos controller, int controllers,
                                       boolean tooLarge) {
        Map<ModuleKind, Integer> counts = new EnumMap<>(ModuleKind.class);
        found.values().forEach(k -> counts.merge(k, 1, Integer::sum));
        List<Problem> problems = new ArrayList<>();
        if (tooLarge) {
            problems.add(new Problem(Problem.Kind.TOO_LARGE, null, MAX_MODULES));
        }
        if (controllers > 0) {
            problems.add(new Problem(Problem.Kind.SECOND_CONTROLLER, null, controllers));
        }
        for (ModuleKind k : ModuleKind.values()) { // ordem fixa nas mensagens
            int have = counts.getOrDefault(k, 0);
            if (!blueprint.accepts(k)) {
                if (have > 0) {
                    problems.add(new Problem(Problem.Kind.INCOMPATIBLE, k, have));
                }
            } else if (have < blueprint.minimum().get(k)) {
                problems.add(new Problem(Problem.Kind.MISSING, k, blueprint.minimum().get(k) - have));
            }
        }
        int casings = counts.getOrDefault(ModuleKind.CASING, 0);
        int working = found.size() - casings;
        if (working > LOAD_PER_CASING * casings && casings >= blueprint.minimum().get(ModuleKind.CASING)) {
            problems.add(new Problem(Problem.Kind.OVERLOADED_FRAME, ModuleKind.CASING, Math.ceilDiv(working, LOAD_PER_CASING) - casings));
        }
        int loose = 0;
        for (Map.Entry<GridPos, ModuleKind> e : found.entrySet()) {
            boolean held = e.getValue() == ModuleKind.CASING;
            for (Face f : Face.values()) {
                GridPos next = e.getKey().relative(f);
                held |= next.equals(controller) || found.get(next) == ModuleKind.CASING;
            }
            loose += held ? 0 : 1;
        }
        if (loose > 0) {
            problems.add(new Problem(Problem.Kind.UNSUPPORTED, null, loose));
        }
        return new ModularLayout(counts, problems);
    }
}
