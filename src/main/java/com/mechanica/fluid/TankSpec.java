package com.mechanica.fluid;

import com.mechanica.physics.Constants;

/**
 * Reservatorio ligado aos tubos pela base.
 *
 * @param volumeM3 volume (m³); 0 = juncao de tubos, que nao armazena
 * @param baseAreaM2 area da base (m²), que define a altura do liquido
 * @param vented aberto a atmosfera (so faz diferenca para liquidos); fechado, o ar preso e comprimido pelo liquido
 * @param maxPressurePa pressao absoluta maxima suportada (Pa)
 */
public record TankSpec(double volumeM3, double baseAreaM2, boolean vented, double maxPressurePa) {
    public TankSpec {
        FluidChecks.nonNegative(volumeM3, "volumeM3");
        FluidChecks.positive(baseAreaM2, "baseAreaM2");
        FluidChecks.positive(maxPressurePa, "maxPressurePa");
        if (maxPressurePa <= Constants.STANDARD_ATMOSPHERE) {
            throw new IllegalArgumentException("maxPressurePa deve ser maior que a atmosferica: " + maxPressurePa);
        }
    }

    public static TankSpec open(double volumeM3, double baseAreaM2, double maxPressurePa) {
        return new TankSpec(volumeM3, baseAreaM2, true, maxPressurePa);
    }

    public static TankSpec closed(double volumeM3, double baseAreaM2, double maxPressurePa) {
        return new TankSpec(volumeM3, baseAreaM2, false, maxPressurePa);
    }

    /** Encontro de tubos, sem volume. */
    public static TankSpec junction(double maxPressurePa) {
        return new TankSpec(0.0, 1.0, true, maxPressurePa);
    }

    public double heightMeters() {
        return volumeM3 / baseAreaM2;
    }
}
