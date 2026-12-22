package com.mechanica.api.component;

/**
 * Tipo de componente industrial (rolamento, eixo, engrenagem...). Detalhes no Modulo 08.
 *
 * <p>Contrato MINIMO do Modulo 02: apenas identifica o elemento e sua chave de traducao.
 * Propriedades fisicas/operacionais serao adicionadas pelos modulos responsaveis.
 *
 * @param translationKey chave de traducao do nome exibido
 */
public record ComponentType(String translationKey) {
    public ComponentType {
        if (translationKey == null || translationKey.isBlank()) {
            throw new IllegalArgumentException("translationKey obrigatoria");
        }
    }
}
