package com.mechanica.physics.rotation;

/** Relacoes escalares de dinamica de rotacao em torno de um eixo fixo. */
public final class AngularKinematics {
    private AngularKinematics() {}

    static void requirePositiveInertia(double inertiaKgM2) {
        if (!(inertiaKgM2 > 0.0) || !Double.isFinite(inertiaKgM2)) {
            throw new IllegalArgumentException("Inercia deve ser > 0: " + inertiaKgM2);
        }
    }

    /** alpha = tau_liquido / J (rad/s²), com torque em N·m e inercia em kg·m². */
    public static double angularAcceleration(double netTorqueNewtonMeters, double inertiaKgM2) {
        requirePositiveInertia(inertiaKgM2);
        if (!Double.isFinite(netTorqueNewtonMeters)) {
            throw new IllegalArgumentException("Torque nao finito: " + netTorqueNewtonMeters);
        }
        return netTorqueNewtonMeters / inertiaKgM2;
    }

    /** Tempo (s) para parar de |omega| com desaceleracao constante de modulo {@code decelMagnitude} (rad/s²). */
    public static double timeToStop(double omega, double decelMagnitude) {
        if (!(decelMagnitude > 0.0) || !Double.isFinite(decelMagnitude) || !Double.isFinite(omega)) {
            throw new IllegalArgumentException("Desaceleracao deve ser > 0 e omega finito");
        }
        return Math.abs(omega) / decelMagnitude;
    }

    /** Tempo (s) para inverter o sentido ate a velocidade {@code |targetOmega|}: parar e acelerar no outro sentido. */
    public static double timeToReverse(double omega, double targetOmegaMagnitude, double alphaMagnitude) {
        if (!(alphaMagnitude > 0.0) || !Double.isFinite(alphaMagnitude) || !Double.isFinite(omega)
                || !(targetOmegaMagnitude >= 0.0) || !Double.isFinite(targetOmegaMagnitude)) {
            throw new IllegalArgumentException("Argumentos invalidos para timeToReverse");
        }
        return (Math.abs(omega) + targetOmegaMagnitude) / alphaMagnitude;
    }
}
