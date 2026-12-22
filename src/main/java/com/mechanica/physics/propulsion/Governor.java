package com.mechanica.physics.propulsion;

/**
 * Regulador de rotacao: abre ou fecha a alimentacao de um motor (vapor, combustivel, tensao) para manter uma velocidade.
 * Controle proporcional e integral; a parte integral nao acumula enquanto a saida esta no limite.
 */
public final class Governor {
    private final double proportional;
    private final double integral;
    private double accumulated;

    /**
     * @param proportional abertura por erro relativo (ex.: 5 = 10 % abaixo da meta abre 50 %)
     * @param integral abertura por erro relativo e por segundo
     * @param accumulated estado salvo, de 0 a 1
     */
    public Governor(double proportional, double integral, double accumulated) {
        if (!(proportional > 0.0) || !(integral >= 0.0) || !Double.isFinite(proportional + integral)
                || !(accumulated >= 0.0 && accumulated <= 1.0)) {
            throw new IllegalArgumentException("Regulador invalido");
        }
        this.proportional = proportional;
        this.integral = integral;
        this.accumulated = accumulated;
    }

    /** Estado a persistir. */
    public double accumulated() {
        return accumulated;
    }

    /** @return abertura de 0 a 1; meta zero ou negativa fecha e zera o regulador */
    public double update(double targetOmega, double omega, double seconds) {
        if (!Double.isFinite(targetOmega + omega) || !(seconds > 0.0) || !Double.isFinite(seconds)) {
            throw new IllegalArgumentException("Leitura invalida do regulador");
        }
        if (targetOmega <= 0.0) {
            accumulated = 0.0;
            return 0.0;
        }
        double error = (targetOmega - omega) / targetOmega;
        double raw = proportional * error + accumulated;
        boolean pushing = (raw >= 1.0 && error > 0.0) || (raw <= 0.0 && error < 0.0);
        if (!pushing) {
            accumulated = Math.clamp(accumulated + integral * error * seconds, 0.0, 1.0);
        }
        return Math.clamp(proportional * error + accumulated, 0.0, 1.0);
    }
}
