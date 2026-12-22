package com.mechanica.thermal.combustion;

/**
 * Balanco da queima. O ar necessario por joule e praticamente o mesmo para combustiveis solidos comuns (regra de
 * Thornton, ~3 MJ por kg de ar). Nao ha dissociacao nem umidade, entao a chama calculada e um pouco mais quente que
 * a real.
 */
public final class CombustionMath {
    /** Calor liberado por kg de ar consumido (J/kg). */
    public static final double ENERGY_PER_AIR_KG = 3.0e6;
    /** Calor especifico medio dos gases quentes (J/(kg·K)), representativo. */
    public static final double GAS_SPECIFIC_HEAT = 1200.0;

    private CombustionMath() {}

    /** Ar fornecido / ar necessario. Abaixo de 1 falta ar; acima de 1 sobra. */
    public static double airRatio(double airKgPerS, double fuelWatts) {
        return airKgPerS * ENERGY_PER_AIR_KG / fuelWatts;
    }

    /** Fracao do combustivel que queima de fato: a falta de ar deixa o resto sair como fumaca e fuligem. */
    public static double burntFraction(double airRatio) {
        return Math.min(1.0, airRatio);
    }

    /** Vazao de gases (kg/s): ar mais combustivel. */
    public static double gasFlow(FuelKind kind, double airKgPerS, double fuelWatts) {
        return airKgPerS + fuelWatts / kind.heatingValueJPerKg();
    }

    /** Temperatura adiabatica da chama (K): todo o calor liberado aquece os gases a partir da temperatura do ar. */
    public static double flameTemperature(FuelKind kind, double airKgPerS, double fuelWatts, double airKelvin) {
        double released = fuelWatts * burntFraction(airRatio(airKgPerS, fuelWatts));
        return airKelvin + released / (gasFlow(kind, airKgPerS, fuelWatts) * GAS_SPECIFIC_HEAT);
    }
}
