package com.mechanica.structures.vehicle;

/**
 * O que so um aviao mostra; tudo NaN nos outros.
 *
 * @param stall velocidade em que ele estola com o peso e os flapes de agora (m/s)
 * @param height das rodas ao chao (m), ate {@link Glide#LOOK_DOWN}
 * @param flaps de 0 a 1
 * @param gear trem de pouso: 0 = baixado, 1 = recolhido; NaN sem trem que se recolha
 */
public record FlightReading(double stall, double height, double flaps, double gear) {
    public static final FlightReading NONE = new FlightReading(Double.NaN, Double.NaN, Double.NaN, Double.NaN);

    public boolean shown() {
        return !Double.isNaN(height);
    }
}
