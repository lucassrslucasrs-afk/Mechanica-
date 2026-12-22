package com.mechanica.api.energy;

/**
 * Tipo de energia (ex.: mecanica, eletrica, termica). Detalhes no Modulo 16.
 *
 * <p>Contrato MINIMO do Modulo 02: apenas identifica o elemento e sua chave de traducao.
 * Propriedades fisicas/operacionais serao adicionadas pelos modulos responsaveis.
 *
 * @param translationKey chave de traducao do nome exibido
 */
public record EnergyType(String translationKey) {
    public EnergyType {
        if (translationKey == null || translationKey.isBlank()) {
            throw new IllegalArgumentException("translationKey obrigatoria");
        }
    }
}
