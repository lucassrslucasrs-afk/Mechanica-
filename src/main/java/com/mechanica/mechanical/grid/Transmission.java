package com.mechanica.mechanical.grid;

/**
 * Como uma ponta de eixo se liga ao no do bloco.
 *
 * @param ratio velocidade da ponta dividida pela do no; negativa = gira ao contrario
 * @param efficiency parte da potencia que passa, em (0, 1]
 * @param engaged falso = solta: nada passa
 */
public record Transmission(double ratio, double efficiency, boolean engaged) {
    /** Ligacao rigida. */
    public static final Transmission DIRECT = new Transmission(1.0, 1.0, true);
    public static final Transmission RELEASED = new Transmission(1.0, 1.0, false);

    public Transmission {
        if (ratio == 0.0 || !Double.isFinite(ratio) || !(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("Transmissao invalida: " + ratio + ", " + efficiency);
        }
    }
}
