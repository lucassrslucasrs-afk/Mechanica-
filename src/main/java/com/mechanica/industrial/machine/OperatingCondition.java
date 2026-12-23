package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;

/**
 * Faixa de uma grandeza em que a maquina trabalha.
 *
 * @param below estado quando a leitura esta abaixo de {@code min} (ou nao existe)
 * @param above estado quando passa de {@code max}
 */
public record OperatingCondition(Quantity quantity, double min, double max, MachineState below, MachineState above) {
    public OperatingCondition {
        if (quantity == null || !(min <= max) || !Double.isFinite(min) || below == null || above == null
                || below == MachineState.OPERATING || above == MachineState.OPERATING) {
            throw new IllegalArgumentException("Condicao invalida para " + quantity);
        }
    }

    /** Precisa de um minimo; abaixo dele, espera. */
    public static OperatingCondition atLeast(Quantity quantity, double min) {
        return new OperatingCondition(quantity, min, Double.POSITIVE_INFINITY, MachineState.IDLE, MachineState.OVERLOADED);
    }

    /** Espera abaixo do minimo e entra em sobrecarga acima do maximo. */
    public static OperatingCondition between(Quantity quantity, double min, double max) {
        return new OperatingCondition(quantity, min, max, MachineState.IDLE, MachineState.OVERLOADED);
    }
}
