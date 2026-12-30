package com.mechanica.structures.vehicle;

/**
 * Asa inclinada em torno do bordo de ataque, como a desenha o bloco.
 *
 * @param tiltRad positivo levanta o lado esquerdo do piloto (olhando para onde aponta o bordo de ataque); negativo, o direito
 */
public record WingSpec(double tiltRad) implements PartSpec {
    public static final WingSpec FLAT = new WingSpec(0.0);
}
