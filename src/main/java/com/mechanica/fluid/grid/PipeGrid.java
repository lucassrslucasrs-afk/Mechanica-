package com.mechanica.fluid.grid;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Todas as tubulacoes de um mundo. Pecas vizinhas com pontas encostadas se ligam sozinhas; cada conjunto ligado e uma
 * {@link PipeRun}. Os canos nao guardam fluido: a cada passo, o que sai de umas pontas entra nas outras.
 */
public final class PipeGrid {
    /** Diz o que ha do outro lado de uma ponta solta; nulo se nada. */
    public interface Surroundings {
        PipePort port(GridPos part, Face side);
    }

    /** Peca e os comandos dela. */
    static final class Entry {
        final GridPos pos;
        final PipePart part;
        /** Abertura da valvula ou rotacao da bomba em relacao a nominal. */
        double control;
        PipeRun run;
        /** Vazao no ultimo passo (m³/s) e potencia que a bomba pede. */
        double flow;
        double pumpWatts;

        Entry(GridPos pos, PipePart part) {
            this.pos = pos;
            this.part = part;
            this.control = part.kind() == PipePart.Kind.PUMP ? 0.0 : 1.0;
        }
    }

    private final int maxParts;
    private final Function<String, FluidProperties> fluids;
    private final Map<GridPos, Entry> entries = new LinkedHashMap<>();
    private List<PipeRun> runs = List.of();
    private boolean dirty;

    /** @param fluids propriedades de cada fluido; nulo se ele nao corre em canos */
    public PipeGrid(int maxParts, Function<String, FluidProperties> fluids) {
        this.maxParts = maxParts;
        this.fluids = fluids;
    }

    /** Poe uma peca; se ja havia uma ali, troca e guarda o comando. Falso se a rede esta cheia. */
    public boolean add(GridPos pos, PipePart part) {
        Entry old = entries.get(pos);
        if (old == null && entries.size() >= maxParts) {
            return false;
        }
        if (old != null && old.part.equals(part)) {
            return true;
        }
        Entry e = new Entry(pos, part);
        if (old != null && old.part.kind() == part.kind()) {
            e.control = old.control;
        }
        entries.put(pos, e);
        dirty = true;
        return true;
    }

    public void remove(GridPos pos) {
        dirty |= entries.remove(pos) != null;
    }

    public boolean contains(GridPos pos) {
        return entries.containsKey(pos);
    }

    public int size() {
        return entries.size();
    }

    /** Abertura de uma valvula, de 0 a 1, ou rotacao de uma bomba como fracao da nominal. */
    public void setControl(GridPos pos, double value) {
        if (!(value >= 0.0) || !Double.isFinite(value)) {
            throw new IllegalArgumentException("Comando invalido: " + value);
        }
        Entry e = entries.get(pos);
        if (e != null) {
            e.control = value;
        }
    }

    /** Vazao pela peca (m³/s). Num cano comum e a de todo o conjunto. */
    public double flow(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null ? 0.0 : e.part.kind() == PipePart.Kind.PIPE ? (e.run == null ? 0.0 : e.run.throughput()) : e.flow;
    }

    public double pumpWatts(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null ? 0.0 : e.pumpWatts;
    }

    /** Fluido que passou por ultimo, ou nulo. */
    public String fluid(GridPos pos) {
        Entry e = entries.get(pos);
        return e == null || e.run == null ? null : e.run.fluid();
    }

    public void advance(double seconds, Surroundings around) {
        if (dirty) {
            rebuild();
        }
        for (PipeRun run : runs) {
            run.advance(seconds, around, fluids);
        }
    }

    private Entry linked(Entry e, Face side) {
        Entry other = e.part.ends().contains(side) ? entries.get(e.pos.relative(side)) : null;
        return other != null && other.part.ends().contains(side.opposite()) ? other : null;
    }

    private void rebuild() {
        dirty = false;
        List<PipeRun> old = runs;
        List<PipeRun> made = new ArrayList<>();
        Map<GridPos, Entry> waiting = new LinkedHashMap<>(entries);
        while (!waiting.isEmpty()) {
            Entry start = waiting.values().iterator().next();
            waiting.remove(start.pos);
            List<Entry> members = new ArrayList<>(List.of(start));
            ArrayDeque<Entry> open = new ArrayDeque<>(members);
            while (!open.isEmpty()) {
                Entry e = open.poll();
                for (Face f : Face.values()) {
                    Entry next = linked(e, f);
                    if (next != null && waiting.remove(next.pos) != null) {
                        members.add(next);
                        open.add(next);
                    }
                }
            }
            PipeRun run = new PipeRun(members, this::linked);
            members.forEach(m -> m.run = run);
            made.add(run);
        }
        // o pouco que estava em transito segue com o conjunto onde ficou a primeira peca
        Map<GridPos, PipeRun> homes = new HashMap<>();
        entries.forEach((pos, e) -> homes.put(pos, e.run));
        for (PipeRun r : old) {
            PipeRun home = homes.get(r.anchor());
            if (home != null) {
                home.inherit(r);
            }
        }
        runs = made;
    }
}
