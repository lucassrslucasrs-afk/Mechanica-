package com.mechanica.fluid;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/** Conteudo de um reservatorio, para salvar e restaurar. */
public record FluidContents(double massKg, double kelvin) {
    public static final double MAX_STORED_KG = 1.0e12;
    public static final double MAX_STORED_KELVIN = 1.0e5;

    public FluidContents {
        if (!(massKg >= 0.0 && massKg <= MAX_STORED_KG) || !(kelvin > 0.0 && kelvin <= MAX_STORED_KELVIN)) {
            throw new IllegalArgumentException("Conteudo de fluido invalido: " + massKg + " kg, " + kelvin + " K");
        }
    }

    public static FluidContents fromStored(double massKg, double kelvin) throws DataCorruptionException {
        Validate.inRange(massKg, 0.0, MAX_STORED_KG, "massKg");
        Validate.inRange(kelvin, 1.0e-6, MAX_STORED_KELVIN, "kelvin");
        return new FluidContents(massKg, kelvin);
    }
}
