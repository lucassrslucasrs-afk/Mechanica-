package com.mechanica.electrical.storage;

/** Motivo pelo qual a potencia aceita foi menor que a pedida. */
public enum BatteryLimit {
    NONE,
    /** Limite de potencia (derating termico incluido). */
    POWER,
    /** Bateria cheia (carga) ou sem energia suficiente (descarga parcial). */
    CAPACITY,
    EMPTY,
    FULL,
    /** Fora da janela de temperatura: protecao ativa. */
    TEMPERATURE,
    /** Tipo de conexao nao permite este sentido. */
    PORT_MODE,
    /** Saude abaixo do fim de vida: inoperante ate ser substituida. */
    WORN_OUT
}
