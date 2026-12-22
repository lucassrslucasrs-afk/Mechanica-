package com.mechanica.api.instrument;

/**
 * Tipo de instrumento de medicao/monitoramento. Detalhes nos Modulos 41/45.
 *
 * <p>Contrato MINIMO do Modulo 02: apenas identifica o elemento e sua chave de traducao.
 * Propriedades fisicas/operacionais serao adicionadas pelos modulos responsaveis.
 *
 * @param translationKey chave de traducao do nome exibido
 */
public record InstrumentType(String translationKey) {
    public InstrumentType {
        if (translationKey == null || translationKey.isBlank()) {
            throw new IllegalArgumentException("translationKey obrigatoria");
        }
    }
}
