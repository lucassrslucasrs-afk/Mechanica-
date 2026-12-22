package com.mechanica.thermal;

import com.mechanica.materials.PhysicalProperties;

/**
 * Propriedades termicas de um corpo.
 *
 * @param heatCapacityJPerK capacidade termica (massa termica) em J/K (> 0)
 * @param ambientConductanceWPerK condutancia para o ambiente em W/K (>= 0; 0 = isolado)
 */
public record ThermalSpec(double heatCapacityJPerK, double ambientConductanceWPerK) {
    public ThermalSpec {
        if (!(heatCapacityJPerK > 0.0) || !Double.isFinite(heatCapacityJPerK)) {
            throw new IllegalArgumentException("Capacidade termica deve ser > 0: " + heatCapacityJPerK);
        }
        if (!(ambientConductanceWPerK >= 0.0) || !Double.isFinite(ambientConductanceWPerK)) {
            throw new IllegalArgumentException("Condutancia deve ser >= 0: " + ambientConductanceWPerK);
        }
    }

    /** Capacidade a partir do material (Modulo 07) e do volume: C = rho · V · c. */
    public static ThermalSpec of(PhysicalProperties material, double volumeCubicMeters, double ambientConductanceWPerK) {
        if (!(volumeCubicMeters > 0.0) || !Double.isFinite(volumeCubicMeters)) {
            throw new IllegalArgumentException("Volume deve ser > 0: " + volumeCubicMeters);
        }
        return new ThermalSpec(material.volumetricHeatCapacity() * volumeCubicMeters, ambientConductanceWPerK);
    }

    /** Constante de tempo C/h (s); infinita se o corpo e isolado. */
    public double timeConstantSeconds() {
        return ambientConductanceWPerK == 0.0 ? Double.POSITIVE_INFINITY : heatCapacityJPerK / ambientConductanceWPerK;
    }
}
