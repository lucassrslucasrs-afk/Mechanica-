package com.mechanica.thermal.combustion;

/**
 * Caracteristicas de uma fornalha.
 *
 * @param maxFuelWatts maior taxa de queima (W de energia do combustivel, > 0)
 * @param maxAirKgPerS maior vazao de ar (kg/s, > 0)
 * @param heatTransferWPerK contato entre os gases (ou a lava) e o corpo aquecido, U·A (W/K, > 0)
 * @param maxOperatingKelvin temperatura do corpo em que a protecao corta a alimentacao (K, > 0)
 */
public record FireboxSpec(double maxFuelWatts, double maxAirKgPerS, double heatTransferWPerK, double maxOperatingKelvin) {
    /** Fracao da maxima (em K) abaixo da qual a fornalha volta a queimar apos um corte. */
    public static final double RESTART_FRACTION = 0.95;

    public FireboxSpec {
        requirePositive(maxFuelWatts, "maxFuelWatts");
        requirePositive(maxAirKgPerS, "maxAirKgPerS");
        requirePositive(heatTransferWPerK, "heatTransferWPerK");
        requirePositive(maxOperatingKelvin, "maxOperatingKelvin");
    }

    /** Fornalha cujo ar no maximo atende a queima maxima com a folga {@code airRatio} (1,2 = 20 % de sobra). */
    public static FireboxSpec withAirRatio(double maxFuelWatts, double airRatio, double heatTransferWPerK,
                                           double maxOperatingKelvin) {
        return new FireboxSpec(maxFuelWatts, airRatio * maxFuelWatts / CombustionMath.ENERGY_PER_AIR_KG,
                heatTransferWPerK, maxOperatingKelvin);
    }

    static void requirePositive(double v, String name) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " deve ser > 0 e finito: " + v);
        }
    }
}
