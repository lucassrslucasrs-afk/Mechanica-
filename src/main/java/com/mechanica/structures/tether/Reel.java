package com.mechanica.structures.tether;

/**
 * Guincho: um tambor de raio {@code RADIUS} enrolando o cabo. O comprimento muda com o giro do eixo (ω·r) e o eixo sente o
 * torque da tracao do cabo (T·r): levantar uma tonelada com o tambor de 0,2 m pede ~2 kN·m no eixo, como um guincho de verdade.
 */
public final class Reel {
    private Reel() {}

    public static final double RADIUS = 0.2;
    public static final double MIN_LENGTH = 1.0;

    /** Comprimento depois de girar {@code omega} (rad/s, positivo enrola) por {@code dt} segundos. */
    public static double wound(double length, double omega, double dt, double maxLength) {
        return Math.clamp(length - omega * RADIUS * dt, MIN_LENGTH, maxLength);
    }

    /** Torque que o cabo faz no eixo (N·m). */
    public static double torque(double tension) {
        return Math.max(0.0, tension) * RADIUS;
    }
}
