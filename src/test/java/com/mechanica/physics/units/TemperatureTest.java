package com.mechanica.physics.units;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TemperatureTest {
    private static void near(double a, double b) {
        assertTrue(Math.abs(a - b) < 1e-9, a + " != " + b);
    }

    @Test
    void celsiusKelvinRoundTrip() {
        near(293.15, Temperature.celsiusToKelvin(20.0));
        near(0.0, Temperature.celsiusToKelvin(Temperature.ABSOLUTE_ZERO_CELSIUS));
        near(37.0, Temperature.kelvinToCelsius(Temperature.celsiusToKelvin(37.0)));
    }

    @Test
    void displayUnits() {
        near(293.15, TemperatureDisplayUnit.KELVIN.fromKelvin(293.15));
        near(20.0, TemperatureDisplayUnit.CELSIUS.fromKelvin(293.15));
        near(68.0, TemperatureDisplayUnit.FAHRENHEIT.fromKelvin(293.15));
        near(212.0, TemperatureDisplayUnit.FAHRENHEIT.fromKelvin(373.15));
    }
}
