package com.mechanica.physics.units;

/**
 * Conversoes centralizadas de temperatura. Internamente o Mechanica usa Kelvin (K);
 * graus Celsius existem apenas em configuracao e interface.
 */
public final class Temperature {
    /** Zero absoluto em graus Celsius (definicao do SI: 0 K = -273,15 °C). */
    public static final double ABSOLUTE_ZERO_CELSIUS = -273.15;

    private Temperature() {}

    public static double celsiusToKelvin(double celsius) {
        return celsius - ABSOLUTE_ZERO_CELSIUS;
    }

    public static double kelvinToCelsius(double kelvin) {
        return kelvin + ABSOLUTE_ZERO_CELSIUS;
    }
}
