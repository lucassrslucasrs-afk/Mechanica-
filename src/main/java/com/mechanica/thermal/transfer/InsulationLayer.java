package com.mechanica.thermal.transfer;

import com.mechanica.materials.PhysicalProperties;

/**
 * Camada plana de material atravessada pelo calor.
 *
 * @param conductivityWPerMK condutividade termica (> 0)
 * @param thicknessMeters espessura (> 0)
 */
public record InsulationLayer(double conductivityWPerMK, double thicknessMeters) {
    public InsulationLayer {
        HeatTransferMath.requirePositive(conductivityWPerMK, "conductivityWPerMK");
        HeatTransferMath.requirePositive(thicknessMeters, "thicknessMeters");
    }

    public static InsulationLayer of(PhysicalProperties material, double thicknessMeters) {
        return new InsulationLayer(material.thermalConductivity(), thicknessMeters);
    }

    /** Resistencia por unidade de area L/k, em m²·K/W. */
    public double areaResistance() {
        return thicknessMeters / conductivityWPerMK;
    }
}
