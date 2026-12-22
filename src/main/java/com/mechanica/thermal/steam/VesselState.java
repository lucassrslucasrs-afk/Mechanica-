package com.mechanica.thermal.steam;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Estado persistente de um vaso. Massa e energia definem temperatura, pressao e quanto e vapor.
 *
 * @param energyJoules energia interna, em relacao a agua liquida no ponto triplo (>= 0)
 */
public record VesselState(double massKg, double energyJoules, boolean reliefOpen, boolean ruptured) {
    public static final double MAX_STORED_KG = 1.0e9;
    /** Maior energia por kg aceita na leitura (J/kg). */
    public static final double MAX_ENERGY_PER_KG = 1.0e7;
    public static final VesselState EMPTY = new VesselState(0.0, 0.0, false, false);

    public VesselState {
        if (!(massKg >= 0.0 && massKg <= MAX_STORED_KG)
                || !(energyJoules >= 0.0 && energyJoules <= MAX_ENERGY_PER_KG * massKg)) {
            throw new IllegalArgumentException("Estado de vaso invalido: " + massKg + " kg, " + energyJoules + " J");
        }
    }

    public static VesselState fromStored(double massKg, double energyJoules, boolean reliefOpen, boolean ruptured)
            throws DataCorruptionException {
        Validate.inRange(massKg, 0.0, MAX_STORED_KG, "massKg");
        Validate.inRange(energyJoules, 0.0, MAX_ENERGY_PER_KG * massKg, "energyJoules");
        return new VesselState(massKg, energyJoules, reliefOpen, ruptured);
    }
}
