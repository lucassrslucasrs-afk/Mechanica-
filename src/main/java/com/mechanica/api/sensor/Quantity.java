package com.mechanica.api.sensor;

/** Grandezas mensuraveis/controlaveis, com a unidade padrao interna (ver Parte II do plano). */
public enum Quantity {
    ROTATION_SPEED("RPM"),
    TORQUE("N·m"),
    POWER("W"),
    ENERGY("J"),
    TEMPERATURE("K"),
    PRESSURE("Pa"),
    VOLTAGE("V"),
    CURRENT("A"),
    FLUID_FLOW("m³/s"),
    /** Nivel de reservatorio como fracao 0..1. */
    FILL_FRACTION("fracao"),
    ITEM_COUNT("itens"),
    /** Estado de maquina, pela ordem de {@code MachineState}. */
    MACHINE_STATE("estado"),
    /** Posicao de um atuador, de 0 (recolhido, fechado, solto) a 1. */
    POSITION("posicao");

    private final String unitSymbol;

    Quantity(String unitSymbol) {
        this.unitSymbol = unitSymbol;
    }

    public String unitSymbol() {
        return unitSymbol;
    }
}
