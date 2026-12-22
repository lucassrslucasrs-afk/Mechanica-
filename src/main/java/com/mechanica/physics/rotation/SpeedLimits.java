package com.mechanica.physics.rotation;

/**
 * Limites de velocidade de um componente, em RPM, por sentido. {@code maxReverseRpm == 0} impede rotacao
 * no sentido negativo (ex.: roda livre); {@code maxForwardRpm == 0} impede o positivo.
 */
public record SpeedLimits(double maxForwardRpm, double maxReverseRpm) {
    /** Resultado de aplicar os limites. */
    public record Limited(double omega, boolean limited) {}

    public SpeedLimits {
        if (!(maxForwardRpm >= 0.0) || !(maxReverseRpm >= 0.0)
                || !Double.isFinite(maxForwardRpm) || !Double.isFinite(maxReverseRpm)) {
            throw new IllegalArgumentException("Limites de RPM devem ser finitos e >= 0");
        }
        if (maxForwardRpm == 0.0 && maxReverseRpm == 0.0) {
            throw new IllegalArgumentException("Pelo menos um sentido deve permitir rotacao");
        }
    }

    public static SpeedLimits symmetric(double maxRpm) {
        return new SpeedLimits(maxRpm, maxRpm);
    }

    /** Limita {@code omega} (rad/s) ao intervalo permitido. */
    public Limited enforce(double omega) {
        if (!Double.isFinite(omega)) {
            throw new IllegalArgumentException("omega nao finito: " + omega);
        }
        double max = Rotation.rpmToRadPerSecond(maxForwardRpm);
        double min = 0.0 - Rotation.rpmToRadPerSecond(maxReverseRpm); // evita -0.0
        if (omega > max) {
            return new Limited(max, true);
        }
        if (omega < min) {
            return new Limited(min, true);
        }
        return new Limited(omega, false);
    }

    /** |omega| como fracao do limite do sentido correspondente (1 = no limite; infinito se o sentido e proibido). */
    public double fractionOfLimit(double omega) {
        if (omega == 0.0) {
            return 0.0;
        }
        double limitRpm = omega > 0.0 ? maxForwardRpm : maxReverseRpm;
        if (limitRpm == 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.abs(Rotation.radPerSecondToRpm(omega)) / limitRpm;
    }
}
