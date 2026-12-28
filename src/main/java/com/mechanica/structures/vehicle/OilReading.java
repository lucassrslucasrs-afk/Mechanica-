package com.mechanica.structures.vehicle;

/**
 * O oleo no painel.
 *
 * @param bar pressao; NaN sem circuito
 * @param dirt sujeira, de 0 a 1
 */
public record OilReading(double bar, double liters, double dirt) {
    public static final OilReading NONE = new OilReading(Double.NaN, 0.0, 0.0);

    public boolean shown() {
        return !Double.isNaN(bar);
    }
}
