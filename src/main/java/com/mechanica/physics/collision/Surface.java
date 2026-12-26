package com.mechanica.physics.collision;

/**
 * Superficie de um bloco.
 *
 * @param friction coeficiente de atrito (>= 0)
 * @param restitution quanto da velocidade de impacto volta, de 0 a 1
 * @param terrain de que o chao e feito, para as rodas
 */
public record Surface(double friction, double restitution, Terrain terrain) {
    /** Valores de gameplay. */
    public static final Surface DEFAULT = new Surface(0.6, 0.0);
    public static final Surface ICE = new Surface(0.05, 0.0);
    public static final Surface BOUNCY = new Surface(0.8, 0.8);

    /** Terra firme. */
    public Surface(double friction, double restitution) {
        this(friction, restitution, Terrain.DIRT);
    }

    public Surface {
        if (terrain == null || !(friction >= 0.0) || !Double.isFinite(friction) || !(restitution >= 0.0 && restitution <= 1.0)) {
            throw new IllegalArgumentException("Superficie invalida: " + friction + ", " + restitution);
        }
    }

    /** Par de superficies: atrito pela media geometrica (gelo contra qualquer coisa escorrega); a mais elastica decide. */
    static Surface combine(Surface a, Surface b) {
        return a == b && a.restitution == 0.0 ? a
                : new Surface(Math.sqrt(a.friction * b.friction), Math.max(a.restitution, b.restitution));
    }
}
