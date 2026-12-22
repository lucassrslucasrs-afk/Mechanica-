package com.mechanica.physics.electrical;

/**
 * Solucao de um circuito serie fonte - linha - carga.
 *
 * @param currentAmperes corrente do circuito (A)
 * @param loadVoltageVolts tensao na carga (V)
 * @param loadPowerWatts potencia entregue a carga (W)
 * @param sourcePowerWatts potencia gerada pela fonte, E·I (W)
 * @param sourceLossWatts perda na resistencia interna da fonte (W)
 * @param lineLossWatts perda na linha de transmissao (W)
 * @param efficiency potencia na carga / potencia da fonte (0 se a fonte nao gera potencia)
 * @param demandMet falso se a carga de potencia constante pede mais do que o circuito consegue entregar
 *        (colapso de tensao); a solucao reporta o ponto de maxima transferencia
 */
public record CircuitSolution(
        double currentAmperes,
        double loadVoltageVolts,
        double loadPowerWatts,
        double sourcePowerWatts,
        double sourceLossWatts,
        double lineLossWatts,
        double efficiency,
        boolean demandMet) {}
