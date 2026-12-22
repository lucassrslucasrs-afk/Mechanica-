package com.mechanica.physics.power;

/**
 * Limites de transmissao de um componente (eixo, acoplamento, correia): torque e potencia maximos.
 * Acima do limite o componente escorrega/limita (o efeito destrutivo e do Modulo 09).
 */
public record TransmissionLimits(double maxTorque, double maxPowerWatts) {
    /** Torque efetivamente transmitido e se foi limitado. */
    public record Limited(double torque, boolean limited) {}

    public TransmissionLimits {
        if (!(maxTorque > 0.0) || !(maxPowerWatts > 0.0) || !Double.isFinite(maxTorque) || !Double.isFinite(maxPowerWatts)) {
            throw new IllegalArgumentException("Limites devem ser > 0 e finitos");
        }
    }

    public Limited limit(double torque, double omega) {
        if (!Double.isFinite(torque) || !Double.isFinite(omega)) {
            throw new IllegalArgumentException("torque e omega devem ser finitos");
        }
        double cap = maxTorque;
        double w = Math.abs(omega);
        if (w > MechanicalPower.MIN_OMEGA_FOR_TORQUE) {
            cap = Math.min(cap, maxPowerWatts / w);
        }
        double magnitude = Math.abs(torque);
        if (magnitude <= cap) {
            return new Limited(torque, false);
        }
        return new Limited(Math.copySign(cap, torque), true);
    }
}
