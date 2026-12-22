package com.mechanica.materials.wear;

/**
 * Perfil de desgaste de um tipo de componente.
 *
 * @param ratedLifeSeconds vida de projeto em segundos de operacao nas condicoes nominais (carga e
 *        velocidade nominais, temperatura baixa, lubrificacao total, qualidade 1, resistencia ao
 *        desgaste de referencia 0,5). Deve ser longa: o desgaste nao deve exigir manutencao constante.
 */
public record WearProfile(double ratedLifeSeconds) {
    public static final double MIN_LIFE_SECONDS = 60.0;
    public static final double MAX_LIFE_SECONDS = 1.0e9;

    public WearProfile {
        if (!(ratedLifeSeconds >= MIN_LIFE_SECONDS && ratedLifeSeconds <= MAX_LIFE_SECONDS)) {
            throw new IllegalArgumentException("ratedLifeSeconds fora de [" + MIN_LIFE_SECONDS + ", "
                    + MAX_LIFE_SECONDS + "]: " + ratedLifeSeconds);
        }
    }
}
