package com.mechanica.physics.buoyancy;

import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.selection.GridPos;

/** Onde esta a superficie da agua do mundo em cima ou embaixo de um ponto. */
public final class WaterSurface {
    /** Sem agua por perto. */
    public static final double NONE = Double.NEGATIVE_INFINITY;
    /** Coluna de agua que conta acima de um ponto (blocos). */
    private static final int MAX_DEPTH = 96;

    private WaterSurface() {}

    /** Altura da superficie (m), procurando ate {@code below} metros abaixo do ponto; {@link #NONE} se nao ha agua ali. */
    public static double height(TerrainView terrain, double x, double y, double z, double below) {
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        int cy = (int) Math.floor(y);
        double top = top(terrain, cx, cy, cz);
        if (top == 0.0) {
            int last = (int) Math.floor(y - below);
            while (top == 0.0 && cy > last) {
                top = top(terrain, cx, --cy, cz);
            }
            return top == 0.0 ? NONE : cy + top;
        }
        for (int i = 0; i < MAX_DEPTH && top >= 1.0; i++) {
            double next = top(terrain, cx, cy + 1, cz);
            if (next == 0.0) {
                break;
            }
            top = next;
            cy++;
        }
        return cy + top;
    }

    /** Quanto o ponto esta embaixo da agua (m); zero fora dela. */
    public static double depth(TerrainView terrain, double x, double y, double z) {
        double h = height(terrain, x, y, z, 0.0);
        return h == NONE ? 0.0 : Math.max(0.0, h - y);
    }

    /** Parte de uma peca redonda ou quadrada, com este meio e esta meia altura, que esta na agua: de 0 a 1. */
    public static double share(TerrainView terrain, double x, double y, double z, double half) {
        double h = height(terrain, x, y, z, half);
        return h == NONE ? 0.0 : Math.clamp((h - y + half) / (2.0 * half), 0.0, 1.0);
    }

    private static double top(TerrainView terrain, int x, int y, int z) {
        GridPos p = new GridPos(x, y, z);
        return terrain.isLoaded(p) ? terrain.waterTop(p) : 0.0;
    }
}
