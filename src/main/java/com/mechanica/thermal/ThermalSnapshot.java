package com.mechanica.thermal;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/** Estado persistente de um corpo termico: temperatura no instante em que foi salvo. */
public record ThermalSnapshot(double temperatureKelvin, double savedAtSeconds) {
    public static final double MAX_STORED_KELVIN = 1.0e5;

    public ThermalSnapshot {
        if (!(temperatureKelvin > 0.0 && temperatureKelvin <= MAX_STORED_KELVIN)
                || !(savedAtSeconds >= 0.0) || !Double.isFinite(savedAtSeconds)) {
            throw new IllegalArgumentException("Snapshot termico invalido");
        }
    }

    public static ThermalSnapshot fromStored(double temperatureKelvin, double savedAtSeconds) throws DataCorruptionException {
        Validate.inRange(temperatureKelvin, 1.0e-6, MAX_STORED_KELVIN, "temperatureKelvin");
        Validate.nonNegative(savedAtSeconds, "savedAtSeconds");
        return new ThermalSnapshot(temperatureKelvin, savedAtSeconds);
    }
}
