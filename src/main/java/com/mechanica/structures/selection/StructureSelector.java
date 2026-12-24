package com.mechanica.structures.selection;

import com.mechanica.api.network.Face;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Busca os blocos de uma estrutura a partir de um bloco inicial.
 *
 * <p>A relacao "a e b se movem juntos" e simetrica, entao qualquer bloco da estrutura serve de inicio e da o mesmo
 * resultado. A busca para assim que um limite de tamanho e ultrapassado: o custo e limitado mesmo apontando para uma
 * cidade inteira.
 */
public final class StructureSelector {
    private static final Face[] FACES = Face.values();

    private final StructureView view;
    private final SelectionRequest request;
    /** Leituras ja feitas; nulo como valor = chunk descarregado. */
    private final Map<GridPos, BlockTraits> seen = new HashMap<>();
    private final SortedMap<GridPos, BlockTraits> selected = new TreeMap<>();
    private final Map<SelectionIssue.Kind, SelectionIssue> issues = new EnumMap<>(SelectionIssue.Kind.class);

    private StructureSelector(StructureView view, SelectionRequest request) {
        this.view = view;
        this.request = request;
    }

    public static StructureSelection select(StructureView view, SelectionRequest request) {
        return new StructureSelector(view, request).run();
    }

    private StructureSelection run() {
        GridBox bounds = flood();
        double mass = 0.0;
        for (BlockTraits t : selected.values()) {
            mass += t.massKg();
        }
        if (mass > request.limits().maxMassKg()) {
            report(SelectionIssue.Kind.TOO_HEAVY, null);
        }
        boolean complete = !issues.containsKey(SelectionIssue.Kind.TOO_MANY_BLOCKS)
                && !issues.containsKey(SelectionIssue.Kind.TOO_LARGE) && !issues.containsKey(SelectionIssue.Kind.INVALID_SEED);
        if (complete) {
            inspectEdges();
            for (StructureRole role : request.required()) {
                if (selected.values().stream().noneMatch(t -> t.role() == role)) {
                    report(SelectionIssue.Kind.MISSING_ROLE, null);
                }
            }
        }
        return new StructureSelection(selected, mass, bounds, new ArrayList<>(issues.values()));
    }

    private GridBox flood() {
        GridPos seed = request.seed();
        BlockTraits first = request.allows(seed) ? read(seed) : null;
        if (first == null || !canMove(first)) {
            report(SelectionIssue.Kind.INVALID_SEED, seed);
            return null;
        }
        GridBox bounds = new GridBox(seed, seed);
        ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(seed));
        selected.put(seed, first);
        for (GridPos apart : new TreeSet<>(request.along())) {
            BlockTraits traits = request.allows(apart) && !selected.containsKey(apart) ? read(apart) : null;
            if (traits != null && canMove(traits) && bounds.including(apart).extent() <= request.limits().maxExtent()) {
                bounds = bounds.including(apart);
                selected.put(apart, traits);
                open.add(apart);
            }
        }
        while (!open.isEmpty()) {
            GridPos pos = open.poll();
            BlockTraits traits = selected.get(pos);
            for (Face face : FACES) {
                GridPos next = pos.relative(face);
                if (selected.containsKey(next) || !request.allows(next)) {
                    continue;
                }
                BlockTraits other = read(next);
                if (other == null || !canMove(other) || !linked(pos, traits, face, other)) {
                    continue;
                }
                GridBox grown = bounds.including(next);
                if (grown.extent() > request.limits().maxExtent()) {
                    report(SelectionIssue.Kind.TOO_LARGE, next);
                    return bounds;
                }
                if (selected.size() >= request.limits().maxBlocks()) {
                    report(SelectionIssue.Kind.TOO_MANY_BLOCKS, next);
                    return bounds;
                }
                bounds = grown;
                selected.put(next, other);
                open.add(next);
            }
        }
        return bounds;
    }

    private static boolean canMove(BlockTraits t) {
        return t.mobility() == Mobility.MOVABLE || t.mobility() == Mobility.TERRAIN;
    }

    /** Ligacao obrigatoria: cola ou outra metade do mesmo bloco. */
    private boolean fastened(GridPos a, BlockTraits ta, Face face, BlockTraits tb) {
        return ta.partner() == face || tb.partner() == face.opposite()
                || (!request.bonds().isEmpty() && request.bonds().contains(new Bond(a, face)));
    }

    /** Verdadeiro se {@code a} e o vizinho em {@code face} se movem juntos. Simetrica. */
    private boolean linked(GridPos a, BlockTraits ta, Face face, BlockTraits tb) {
        if (fastened(a, ta, face, tb) || !request.links().isEmpty() && request.links().contains(new Bond(a, face))) {
            return true;
        }
        if (ta.mobility() == Mobility.TERRAIN || tb.mobility() == Mobility.TERRAIN) {
            return false;
        }
        if (ta.support() != null || tb.support() != null) {
            // tocha, alavanca etc.: acompanham so o bloco em que se apoiam
            return ta.support() == face || tb.support() == face.opposite();
        }
        if (request.mode() == SelectionMode.GLUED) {
            return false;
        }
        return request.mode() == SelectionMode.CONNECTED || ta.role() == StructureRole.FRAME || tb.role() == StructureRole.FRAME;
    }

    /** Depois da busca completa: o que a estrutura prende, corta ou deixa para tras. */
    private void inspectEdges() {
        Set<GridPos> left = new HashSet<>();
        for (Map.Entry<GridPos, BlockTraits> e : selected.entrySet()) {
            GridPos pos = e.getKey();
            BlockTraits t = e.getValue();
            if (t.waterlogged()) {
                report(SelectionIssue.Kind.LOSES_WATER, pos);
            }
            if (t.support() != null && !selected.containsKey(pos.relative(t.support()))) {
                report(SelectionIssue.Kind.LOSES_SUPPORT, pos);
            }
            for (Face face : FACES) {
                GridPos next = pos.relative(face);
                if (selected.containsKey(next)) {
                    continue;
                }
                BlockTraits other = read(next);
                if (other == null) {
                    report(SelectionIssue.Kind.UNLOADED, next);
                    continue;
                }
                boolean half = t.partner() == face || (other.partner() == face.opposite());
                if (half) {
                    report(SelectionIssue.Kind.SPLIT_BLOCK, pos);
                } else if (other.mobility() == Mobility.IMMOVABLE && fastened(pos, t, face, other)) {
                    report(SelectionIssue.Kind.HELD_BY_IMMOVABLE, next);
                } else if (other.mobility() == Mobility.MOVABLE && other.support() == face.opposite()) {
                    report(SelectionIssue.Kind.LOSES_SUPPORT, next); // tocha excluida, mas apoiada na estrutura
                } else if (other.mobility() == Mobility.MOVABLE && left.add(next)) {
                    report(SelectionIssue.Kind.LEAVES_NEIGHBORS, next);
                }
            }
        }
    }

    private BlockTraits read(GridPos pos) {
        if (seen.containsKey(pos)) {
            return seen.get(pos);
        }
        BlockTraits t = view.isLoaded(pos) ? view.traits(pos) : null;
        seen.put(pos, t);
        return t;
    }

    private void report(SelectionIssue.Kind kind, GridPos pos) {
        issues.merge(kind, new SelectionIssue(kind, pos, 1), (a, b) -> new SelectionIssue(kind, a.pos(), a.count() + 1));
    }
}
