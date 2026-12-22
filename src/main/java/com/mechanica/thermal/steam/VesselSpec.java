package com.mechanica.thermal.steam;

import com.mechanica.physics.Constants;

/**
 * Vaso de agua e vapor: caldeira ou condensador.
 *
 * @param volumeM3 volume interno
 * @param maxLiquidFraction maior fracao do volume que a alimentacao enche de agua, em (0, 1)
 * @param lowLiquidFraction abaixo desta fracao falta agua: a parede aquecida fica descoberta
 * @param reliefPressurePa pressao absoluta em que a valvula de alivio abre
 * @param reliefAreaM2 area de passagem da valvula de alivio (0 = sem valvula)
 * @param burstPressurePa pressao absoluta em que o vaso rompe
 */
public record VesselSpec(double volumeM3, double maxLiquidFraction, double lowLiquidFraction, double reliefPressurePa,
                         double reliefAreaM2, double burstPressurePa) {
    /** Limite do modelo de vapor, com folga para o ponto critico (~22 MPa). */
    public static final double MAX_BURST_PRESSURE = 1.5e7;

    public VesselSpec {
        SteamMath.requirePositive(volumeM3, "volumeM3");
        SteamMath.requireNonNegative(reliefAreaM2, "reliefAreaM2");
        if (!(lowLiquidFraction >= 0.0 && lowLiquidFraction < maxLiquidFraction && maxLiquidFraction < 1.0)) {
            throw new IllegalArgumentException("Exigido 0 <= minimo < maximo < 1: " + lowLiquidFraction + ", " + maxLiquidFraction);
        }
        if (!(reliefPressurePa > Constants.STANDARD_ATMOSPHERE && reliefPressurePa < burstPressurePa
                && burstPressurePa <= MAX_BURST_PRESSURE)) {
            throw new IllegalArgumentException("Exigido atmosfera < alivio < ruptura <= " + MAX_BURST_PRESSURE + ": "
                    + reliefPressurePa + ", " + burstPressurePa);
        }
    }
}
