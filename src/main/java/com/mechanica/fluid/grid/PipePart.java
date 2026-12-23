package com.mechanica.fluid.grid;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.PumpSpec;
import java.util.Set;

/**
 * Pedaco de tubulacao que ocupa um bloco.
 *
 * @param ends lados abertos
 * @param outlet lado da saida, em bombas; nulo nos outros
 * @param pump nulo se nao empurra
 */
public record PipePart(Kind kind, Set<Face> ends, Face outlet, PumpSpec pump) {
    public enum Kind {
        PIPE,
        VALVE,
        PUMP
    }

    public PipePart {
        ends = Set.copyOf(ends);
        if (kind != Kind.PIPE && ends.size() != 2 || (kind == Kind.PUMP) != (pump != null) || outlet != null && !ends.contains(outlet)) {
            throw new IllegalArgumentException("Peca invalida: " + kind + ", " + ends + ", " + outlet);
        }
    }

    public static PipePart pipe(Set<Face> ends) {
        return new PipePart(Kind.PIPE, ends, null, null);
    }

    public static PipePart valve(Face end) {
        return new PipePart(Kind.VALVE, Set.of(end, end.opposite()), end, null);
    }

    public static PipePart pump(Face outlet, PumpSpec spec) {
        return new PipePart(Kind.PUMP, Set.of(outlet, outlet.opposite()), outlet, spec);
    }
}
