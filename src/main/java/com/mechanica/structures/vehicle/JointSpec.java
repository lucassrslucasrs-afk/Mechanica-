package com.mechanica.structures.vehicle;

/**
 * Como uma articulacao esta posta.
 *
 * @param rolled braco com o eixo na outra direcao: um que sobe e desce passa a ir para os lados
 * @param keys 0 = o jogo escolhe; 1 a 8 = par de teclas, e nos pares elas trocadas
 */
public record JointSpec(JointKind kind, boolean rolled, int keys) implements PartSpec {
    public static final int KEYS = 8;

    public JointSpec {
        if (kind == null || keys < 0 || keys > KEYS) {
            throw new IllegalArgumentException("Articulacao invalida");
        }
    }
}
