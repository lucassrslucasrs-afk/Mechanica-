package com.mechanica.electrical.protection;

/**
 * Elemento termico de curva de tempo inverso (I²t): acumula {@code w += (I² - Ir²)·dt} enquanto I > Ir e relaxa
 * exponencialmente (constante {@code coolingTimeConstantSeconds}) quando I <= Ir. Dispara quando {@code w >= W}.
 * Tempo de disparo a frio com corrente constante: {@code t = W / (I² - Ir²)}.
 */
final class ThermalElement {
    private final double ratingAmperes;
    private final double meltEnergyA2s;
    private final double coolingTimeConstantSeconds;
    private double heat;

    ThermalElement(double ratingAmperes, double meltEnergyA2s, double coolingTimeConstantSeconds) {
        if (!(ratingAmperes > 0.0) || !Double.isFinite(ratingAmperes)) {
            throw new IllegalArgumentException("ratingAmperes deve ser > 0: " + ratingAmperes);
        }
        if (!(meltEnergyA2s > 0.0) || !Double.isFinite(meltEnergyA2s)) {
            throw new IllegalArgumentException("meltEnergyA2s deve ser > 0: " + meltEnergyA2s);
        }
        if (!(coolingTimeConstantSeconds > 0.0) || !Double.isFinite(coolingTimeConstantSeconds)) {
            throw new IllegalArgumentException("coolingTimeConstantSeconds deve ser > 0: " + coolingTimeConstantSeconds);
        }
        this.ratingAmperes = ratingAmperes;
        this.meltEnergyA2s = meltEnergyA2s;
        this.coolingTimeConstantSeconds = coolingTimeConstantSeconds;
    }

    /** Retorna true se atingiu o limite de disparo. */
    boolean update(double currentAmperes, double dt) {
        double i2 = currentAmperes * currentAmperes;
        double r2 = ratingAmperes * ratingAmperes;
        if (i2 > r2) {
            heat += (i2 - r2) * dt;
        } else {
            heat *= Math.exp(-dt / coolingTimeConstantSeconds);
        }
        return heat >= meltEnergyA2s;
    }

    double fraction() {
        return Math.min(1.0, heat / meltEnergyA2s);
    }

    void reset() {
        heat = 0.0;
    }

    double rating() {
        return ratingAmperes;
    }
}
