package com.mechanica.api.machine;

/**
 * Contrato minimo de uma maquina industrial. Entradas, saidas, condicoes operacionais e componentes
 * necessarios serao adicionados como metodos {@code default}/novas interfaces no Modulo 36.
 */
public interface IMachine {
    MachineCategory category();

    MachineState state();

    /** Potencia exigida para operar com carga nominal (W). */
    double requiredPowerWatts();

    /** Potencia efetivamente consumida/produzida agora (W). */
    double currentPowerWatts();
}
