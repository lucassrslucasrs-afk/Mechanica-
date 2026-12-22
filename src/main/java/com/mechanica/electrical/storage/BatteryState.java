package com.mechanica.electrical.storage;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Estado persistente de uma bateria (imutavel).
 *
 * @param storedJoules energia armazenada (J, >= 0)
 * @param temperatureKelvin temperatura (K, > 0)
 * @param health capacidade util atual / nova, em (0, 1]
 * @param throughputJoules energia total movimentada (carga + descarga) durante a vida (J, >= 0), diagnostico
 */
public record BatteryState(double storedJoules, double temperatureKelvin, double health, double throughputJoules) {
    public BatteryState {
        if (!(storedJoules >= 0.0) || !Double.isFinite(storedJoules)) {
            throw new IllegalArgumentException("storedJoules invalido: " + storedJoules);
        }
        if (!(temperatureKelvin > 0.0) || !Double.isFinite(temperatureKelvin)) {
            throw new IllegalArgumentException("temperatureKelvin invalido: " + temperatureKelvin);
        }
        if (!(health > 0.0 && health <= 1.0)) {
            throw new IllegalArgumentException("health fora de (0, 1]: " + health);
        }
        if (!(throughputJoules >= 0.0) || !Double.isFinite(throughputJoules)) {
            throw new IllegalArgumentException("throughputJoules invalido: " + throughputJoules);
        }
    }

    public static BatteryState fresh(double storedJoules, double temperatureKelvin) {
        return new BatteryState(storedJoules, temperatureKelvin, 1.0, 0.0);
    }

    public static BatteryState fromStored(double storedJoules, double temperatureKelvin, double health,
                                          double throughputJoules, BatterySpec spec) throws DataCorruptionException {
        Validate.nonNegative(storedJoules, "storedJoules");
        Validate.inRange(temperatureKelvin, 1.0, 1000.0, "temperatureKelvin");
        Validate.inRange(health, 1.0e-9, 1.0, "health");
        Validate.nonNegative(throughputJoules, "throughputJoules");
        if (storedJoules > spec.capacityJoules() * health * (1.0 + 1.0e-9)) {
            throw new DataCorruptionException("storedJoules acima da capacidade util: " + storedJoules);
        }
        return new BatteryState(storedJoules, temperatureKelvin, health, throughputJoules);
    }
}
