package com.mechanica.physics.buoyancy;

import com.mechanica.physics.Constants;
import com.mechanica.physics.propulsion.AirState;

/**
 * Ar parado em volta do envelope. A pressao sai da densidade, entao um ajuste de densidade muda o ar e o gas por igual.
 *
 * @param density kg/m³ (> 0)
 */
public record Atmosphere(double density, double kelvin) {
    public static final double AIR_MOLAR_MASS = 0.02897;
    public static final double STANDARD_KELVIN = 288.15;

    public Atmosphere {
        if (!(density > 0.0) || !(kelvin > 0.0) || !Double.isFinite(density + kelvin)) {
            throw new IllegalArgumentException("Atmosfera invalida: " + density + " kg/m³, " + kelvin + " K");
        }
    }

    /** Mesma atmosfera de {@link AirState#still}. */
    public static Atmosphere still(double metersAboveSea, double densityFactor) {
        return new Atmosphere(AirState.still(metersAboveSea, densityFactor).density(), STANDARD_KELVIN);
    }

    public double pressurePa() {
        return density * Constants.GAS_CONSTANT / AIR_MOLAR_MASS * kelvin;
    }
}
