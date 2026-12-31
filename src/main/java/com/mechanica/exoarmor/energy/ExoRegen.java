package com.mechanica.exoarmor.energy;

/**
 * Recuperacao de energia. Os amortecedores das calcas e das botas tem um gerador linear (como os amortecedores
 * regenerativos de carro, que devolvem de 20 a 40% da energia): parte do que seguram numa queda vira eletricidade. Na
 * descida a pe, os joelhos freiam o corpo e os geradores devolvem uma parte menor da energia de altura.
 */
public final class ExoRegen {
    private ExoRegen() {}

    /** Fracao da energia de uma queda amortecida que vira carga. */
    public static final double LANDING = 0.30;
    /** Fracao da energia de altura perdida andando para baixo que vira carga. */
    public static final double DESCENT = 0.10;

    /** Energia de uma queda amortecida que vai para a bateria (J). */
    public static double landing(double absorbedJoules) {
        return Math.max(0.0, absorbedJoules) * LANDING;
    }

    /** Energia de uma descida a pe (J): {@code m g h} vezes a fracao, so para baixo. */
    public static double descent(double kg, double droppedMeters) {
        return droppedMeters > 0.0 ? kg * 9.81 * droppedMeters * DESCENT : 0.0;
    }
}
