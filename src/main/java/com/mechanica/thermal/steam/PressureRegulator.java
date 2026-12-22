package com.mechanica.thermal.steam;

/**
 * Regulador proporcional: alimentacao total ate {@code target - band}, caindo a zero em {@code target}. Mantem a
 * caldeira abaixo do alivio sem desperdicar vapor.
 */
public record PressureRegulator(double targetPa, double bandPa) {
    public PressureRegulator {
        SteamMath.requirePositive(targetPa, "targetPa");
        SteamMath.requirePositive(bandPa, "bandPa");
    }

    /** Fracao de alimentacao da fornalha, de 0 a 1. */
    public double demand(double pressurePa) {
        return Math.clamp((targetPa - pressurePa) / bandPa, 0.0, 1.0);
    }
}
