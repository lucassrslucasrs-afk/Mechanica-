package com.mechanica.structures.bearing;

import com.mechanica.physics.Constants;

/**
 * Rosca sem-fim dentro do mancal: o eixo da muitas voltas para uma da estrutura. Com isso um motor pequeno ergue muito peso,
 * devagar, e a estrutura fica firme quando o eixo para. Na volta do caminho ela nao empurra o eixo.
 */
public final class WormGear {
    /** Voltas do eixo para uma da estrutura. */
    public static final double RATIO = 40.0;
    private static final double EFFICIENCY = 0.6;
    /** Atrito do rolamento, em relacao ao peso, e raio em que ele age (m). */
    private static final double FRICTION = 0.02;
    private static final double BEARING_RADIUS = 0.5;

    private WormGear() {}

    /** Rotacao da estrutura (rad/s) para a do eixo. */
    public static double output(double shaftOmega) {
        return shaftOmega / RATIO;
    }

    /**
     * Torque que o eixo sente (N·m), sempre contra o movimento.
     *
     * @param weightTorque torque do peso, positivo no sentido positivo do eixo
     * @param omega rotacao; parado, vale o lado pior, porque ainda nao se sabe para onde vai
     */
    public static double shaftTorque(double massKg, double weightTorque, double omega) {
        double lift = omega == 0.0 ? Math.abs(weightTorque) : Math.max(0.0, -weightTorque * Math.signum(omega));
        return (lift + FRICTION * BEARING_RADIUS * massKg * Constants.STANDARD_GRAVITY) / (RATIO * EFFICIENCY);
    }
}
