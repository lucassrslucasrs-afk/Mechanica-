package com.mechanica.api.machine;

/**
 * Contrato minimo de uma maquina industrial.
 */
public interface IMachine {
    MachineCategory category();

    MachineState state();

    /** Potencia exigida para operar com carga nominal (W). */
    double requiredPowerWatts();

    /** Potencia efetivamente consumida/produzida agora (W). */
    double currentPowerWatts();

    MachineTotals totals();
}
