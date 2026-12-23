package com.mechanica.industrial.machine;

import com.mechanica.thermal.ThermalSpec;

/**
 * Aquecimento de uma maquina.
 *
 * @param maxKelvin acima disso ela para ate esfriar
 * @param heatFraction parte da potencia usada que vira calor no corpo dela
 */
public record MachineThermal(ThermalSpec body, double maxKelvin, double heatFraction) {
    /** Fracao da maxima (em K) em que volta a funcionar depois de superaquecer. */
    public static final double RESTART_FRACTION = 0.9;

    public MachineThermal {
        if (body == null || !(maxKelvin > 0.0) || !Double.isFinite(maxKelvin) || !(heatFraction >= 0.0 && heatFraction <= 1.0)) {
            throw new IllegalArgumentException("Aquecimento invalido");
        }
    }
}
