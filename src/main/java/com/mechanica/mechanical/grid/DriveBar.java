package com.mechanica.mechanical.grid;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;

/**
 * Barra entre dois cardas. Cada um dobra ate {@link #MAX_DEGREES} da direcao em que aponta; com os dois, o eixo pode andar na diagonal
 * ou mudar de direcao.
 */
public final class DriveBar {
    /** Um carda de verdade vai ate uns 45 graus; a folga perdoa quem conta mal os blocos. */
    public static final double MAX_DEGREES = 60.0;
    private static final double TOLERANCE = 1.0e-9;

    public enum Problem {
        NONE, TOO_FAR,
        /** A barra sairia torta demais de um dos dois. */
        TOO_BENT
    }

    private DriveBar() {}

    /**
     * @param to do primeiro carda ate o segundo
     * @param out para onde o primeiro aponta
     * @param farOut para onde o segundo aponta
     */
    public static Problem check(BeltKind kind, GridPos to, Face out, Face farOut) {
        double length = Math.sqrt((double) to.x() * to.x() + (double) to.y() * to.y() + (double) to.z() * to.z());
        double least = length * Math.cos(Math.toRadians(MAX_DEGREES)) - TOLERANCE;
        if (length == 0.0 || along(to, out) < least || -along(to, farOut) < least) {
            return Problem.TOO_BENT;
        }
        return length > kind.reach() ? Problem.TOO_FAR : Problem.NONE;
    }

    private static double along(GridPos d, Face f) {
        GridPos step = new GridPos(0, 0, 0).relative(f);
        return d.x() * step.x() + d.y() * step.y() + d.z() * step.z();
    }

    /** Rotacao do segundo dividida pela do primeiro: a mesma, com o sinal de cada eixo medido pelo lado positivo do mundo. */
    public static double ratio(Face out, Face farOut) {
        return -sign(out) * sign(farOut);
    }

    /** +1 se este lado e o positivo do eixo dele, ou -1. */
    public static double sign(Face f) {
        return f == Face.UP || f == Face.SOUTH || f == Face.EAST ? 1.0 : -1.0;
    }
}
