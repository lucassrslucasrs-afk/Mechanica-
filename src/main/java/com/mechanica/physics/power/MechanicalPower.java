package com.mechanica.physics.power;

/** Relacoes basicas de potencia mecanica (SI): P = T x omega; E = P x t. */
public final class MechanicalPower {
    /** Abaixo deste |omega| (rad/s) nao se calcula torque a partir de potencia. */
    public static final double MIN_OMEGA_FOR_TORQUE = 1.0e-9;

    private MechanicalPower() {}

    /** P = T x omega, em W (torque em N·m, omega em rad/s). Positiva quando o torque acompanha a rotacao. */
    public static double power(double torqueNewtonMeters, double omega) {
        return torqueNewtonMeters * omega;
    }

    /** T = P / omega, em N·m. Lanca excecao se |omega| for praticamente zero (torque indeterminado). */
    public static double torque(double powerWatts, double omega) {
        if (!Double.isFinite(powerWatts) || !Double.isFinite(omega) || Math.abs(omega) < MIN_OMEGA_FOR_TORQUE) {
            throw new IllegalArgumentException("Nao e possivel obter torque de P=" + powerWatts + " W com omega=" + omega);
        }
        return powerWatts / omega;
    }

    /** E = P x t, em J. */
    public static double energy(double powerWatts, double seconds) {
        return powerWatts * seconds;
    }
}
