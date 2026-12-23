package com.mechanica.industrial.machine;

/**
 * Entrada ou saida declarada por uma maquina.
 *
 * @param name nome curto, unico na maquina
 * @param capacity na unidade do meio (itens, m³, W); 0 = sem limite proprio
 */
public record MachinePort(String name, Flow flow, Medium medium, double capacity) {
    public enum Flow {
        INPUT,
        OUTPUT
    }

    public enum Medium {
        ITEM,
        FLUID,
        MECHANICAL,
        ELECTRICAL,
        HEAT
    }

    public MachinePort {
        if (name == null || name.isBlank() || flow == null || medium == null || !(capacity >= 0.0) || !Double.isFinite(capacity)) {
            throw new IllegalArgumentException("Porta invalida: " + name);
        }
    }

    public static MachinePort input(String name, Medium medium, double capacity) {
        return new MachinePort(name, Flow.INPUT, medium, capacity);
    }

    public static MachinePort output(String name, Medium medium, double capacity) {
        return new MachinePort(name, Flow.OUTPUT, medium, capacity);
    }
}
