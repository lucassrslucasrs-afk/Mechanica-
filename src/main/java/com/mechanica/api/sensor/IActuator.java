package com.mechanica.api.sensor;

/** Atuador que controla uma grandeza de um componente fisico dentro de limites seguros. */
public interface IActuator {
    Quantity controlledQuantity();

    double minSetpoint();

    double maxSetpoint();

    /**
     * Solicita um valor. O atuador limita ao intervalo [min, max] e retorna o valor efetivamente
     * aplicado; valor nao finito lanca {@link IllegalArgumentException}.
     */
    double setSetpoint(double requested);
}
