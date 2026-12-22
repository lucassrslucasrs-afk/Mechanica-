package com.mechanica.api.machine;

/**
 * Categoria de maquina (ex.: processamento mecanico, metalurgia). Detalhes no Modulo 36.
 *
 * <p>Contrato MINIMO do Modulo 02: apenas identifica o elemento e sua chave de traducao.
 * Propriedades fisicas/operacionais serao adicionadas pelos modulos responsaveis.
 *
 * @param translationKey chave de traducao do nome exibido
 */
public record MachineCategory(String translationKey) {
    public MachineCategory {
        if (translationKey == null || translationKey.isBlank()) {
            throw new IllegalArgumentException("translationKey obrigatoria");
        }
    }
}
