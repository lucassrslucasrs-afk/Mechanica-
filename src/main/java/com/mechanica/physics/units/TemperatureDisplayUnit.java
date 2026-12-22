package com.mechanica.physics.units;

/** Unidade de temperatura para EXIBICAO. O estado interno e sempre Kelvin. */
public enum TemperatureDisplayUnit {
    CELSIUS("°C"),
    KELVIN("K"),
    FAHRENHEIT("°F");

    private final String symbol;

    TemperatureDisplayUnit(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    /** Converte um valor interno em Kelvin para esta unidade de exibicao. */
    public double fromKelvin(double kelvin) {
        return switch (this) {
            case KELVIN -> kelvin;
            case CELSIUS -> Temperature.kelvinToCelsius(kelvin);
            case FAHRENHEIT -> Temperature.kelvinToCelsius(kelvin) * 9.0 / 5.0 + 32.0;
        };
    }
}
