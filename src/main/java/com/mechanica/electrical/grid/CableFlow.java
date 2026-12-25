package com.mechanica.electrical.grid;

import com.mechanica.api.network.Face;

/**
 * Corrente em cada braco de um cabo, resumida num numero so, para mostrar aos jogadores. Cada braco ocupa quatro bits: um diz se a
 * corrente entra ou sai, e tres dizem a faixa, de 0 (nada) a {@link #OVERLOAD}.
 */
public final class CableFlow {
    public static final int NONE = 0;
    /** Mais do que o cabo aguenta para sempre. */
    public static final int OVERLOAD = 4;
    /** Corrente em que cada faixa comeca (A). */
    private static final double[] STARTS = {0.05, 15.0, 60.0, WireGrid.CABLE_AMPERES};
    /** So desce de faixa abaixo desta fracao do comeco dela: sem a folga, ficaria trocando. */
    private static final double RELEASE = 0.85;
    private static final int BITS = 4;
    private static final int LEVEL_MASK = 7;
    private static final int OUTWARD = 8;

    private CableFlow() {}

    /**
     * @param leaving corrente que sai por cada lado, na ordem de {@link Face}; negativa se entra
     * @param before numero anterior, para nao oscilar entre faixas
     */
    public static int encode(double[] leaving, int before) {
        int out = NONE;
        for (Face f : Face.values()) {
            double amperes = leaving[f.ordinal()];
            int level = level(Math.abs(amperes), level(before, f));
            if (level > 0) {
                out |= (level | (amperes > 0.0 ? OUTWARD : 0)) << BITS * f.ordinal();
            }
        }
        return out;
    }

    private static int level(double amperes, int before) {
        int level = 0;
        while (level < STARTS.length && amperes >= STARTS[level] * (level < before ? RELEASE : 1.0)) {
            level++;
        }
        return level;
    }

    /** Faixa de 0 a {@link #OVERLOAD}. */
    public static int level(int flow, Face side) {
        return flow >> BITS * side.ordinal() & LEVEL_MASK;
    }

    /** Verdadeiro se a corrente vai do cabo para o vizinho deste lado. */
    public static boolean outward(int flow, Face side) {
        return (flow >> BITS * side.ordinal() & OUTWARD) != 0;
    }
}
