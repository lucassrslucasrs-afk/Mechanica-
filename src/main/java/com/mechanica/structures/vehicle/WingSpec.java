package com.mechanica.structures.vehicle;

/**
 * Asa inclinada em torno do bordo de ataque, como a desenha o bloco, e se ela esta estragada.
 *
 * @param tiltRad positivo levanta o lado esquerdo do piloto (olhando para onde aponta o bordo de ataque); negativo, o direito
 * @param torn rasgada ou torta por esforco demais ou por batida: sustenta menos e arrasta mais
 */
public record WingSpec(double tiltRad, boolean torn) implements PartSpec {
    public static final WingSpec FLAT = new WingSpec(0.0, false);

    public WingSpec(double tiltRad) {
        this(tiltRad, false);
    }
}
