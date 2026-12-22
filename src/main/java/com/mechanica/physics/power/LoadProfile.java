package com.mechanica.physics.power;

/**
 * Torque exigido por uma maquina em funcao da velocidade (omega >= 0):
 * {@code T = staticTorque + viscous x omega + quadratic x omega²}.
 * {@code staticTorque} tambem e o torque de partida (descolamento) que a fonte deve vencer em omega = 0.
 *
 * @param staticTorque N·m (atrito seco, resistencia do processo)
 * @param viscous N·m·s/rad (perdas viscosas, moagem)
 * @param quadratic N·m·s²/rad² (ventiladores, bombas, helices)
 */
public record LoadProfile(double staticTorque, double viscous, double quadratic) {
    public LoadProfile {
        requireNonNegative(staticTorque, "staticTorque");
        requireNonNegative(viscous, "viscous");
        requireNonNegative(quadratic, "quadratic");
    }

    private static void requireNonNegative(double v, String name) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser >= 0 e finito: " + v);
        }
    }

    public double requiredTorque(double omega) {
        double w = Math.max(0.0, omega);
        return staticTorque + viscous * w + quadratic * w * w;
    }
}
