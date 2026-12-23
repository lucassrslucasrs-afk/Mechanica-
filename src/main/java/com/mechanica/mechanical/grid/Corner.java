package com.mechanica.mechanical.grid;

import com.mechanica.api.network.Face;

/** Eixo que muda de direcao sem mudar de rotacao, como numa junta cardan. */
public final class Corner {
    /** Parte da potencia que passa. */
    private static final double EFFICIENCY = 0.99;

    private Corner() {}

    /**
     * Ponta {@code out} de um no que gira com a ponta {@code in}. Quem olha para dentro por uma ponta e para fora pela outra ve o
     * mesmo sentido; a rede mede pelo lado positivo do mundo, e por isso o sinal depende das faces.
     */
    public static Transmission between(Face in, Face out) {
        return new Transmission(-sign(in) * sign(out), EFFICIENCY, true);
    }

    private static double sign(Face f) {
        return f == Face.UP || f == Face.SOUTH || f == Face.EAST ? 1.0 : -1.0;
    }
}
