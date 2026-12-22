package com.mechanica.config;

/**
 * Dificuldade da simulacao. Os multiplicadores sao APROXIMACOES DE GAMEPLAY (nao fisicas),
 * a serem rebalanceadas no Modulo 54.
 *
 * <p>Os multiplicadores de perdas escalam apenas as perdas: a eficiencia nunca passa de 100%
 * e a conservacao de energia e preservada em qualquer dificuldade.
 */
public enum SimulationDifficulty {
    CASUAL(0.5, 0.75),
    STANDARD(1.0, 1.0),
    REALISTIC(1.5, 1.25);

    private final double wearMultiplier;
    private final double lossMultiplier;

    SimulationDifficulty(double wearMultiplier, double lossMultiplier) {
        this.wearMultiplier = wearMultiplier;
        this.lossMultiplier = lossMultiplier;
    }

    public double wearMultiplier() {
        return wearMultiplier;
    }

    public double lossMultiplier() {
        return lossMultiplier;
    }
}
