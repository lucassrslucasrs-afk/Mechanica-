package com.mechanica.electrical;

import com.mechanica.physics.electrical.ElectricalMath;

/**
 * Cabo: resistencia TOTAL (ida e volta, modelo de condutor unico com retorno por terra comum) e corrente maxima.
 *
 * @param resistanceOhms resistencia do cabo (ohm), em [1e-9, 1e9]
 * @param maxCurrentAmperes corrente maxima admissivel (A, > 0)
 */
public record CableSpec(double resistanceOhms, double maxCurrentAmperes) {
    public static final double MIN_RESISTANCE = 1.0e-9;
    public static final double MAX_RESISTANCE = 1.0e9;

    public CableSpec {
        if (!(resistanceOhms >= MIN_RESISTANCE && resistanceOhms <= MAX_RESISTANCE)) {
            throw new IllegalArgumentException("Resistencia do cabo fora de [" + MIN_RESISTANCE + ", " + MAX_RESISTANCE
                    + "]: " + resistanceOhms);
        }
        if (!(maxCurrentAmperes > 0.0) || !Double.isFinite(maxCurrentAmperes)) {
            throw new IllegalArgumentException("maxCurrentAmperes deve ser > 0 e finito: " + maxCurrentAmperes);
        }
    }

    /** Cabo de um material (condutividade em S/m, do Modulo 07), comprimento e secao dados. */
    public static CableSpec of(double lengthMeters, double crossSectionSquareMeters, double conductivitySiemensPerMeter,
                               double maxCurrentAmperes) {
        double r = ElectricalMath.wireResistance(lengthMeters, crossSectionSquareMeters, conductivitySiemensPerMeter);
        return new CableSpec(Math.max(r, MIN_RESISTANCE), maxCurrentAmperes);
    }
}
