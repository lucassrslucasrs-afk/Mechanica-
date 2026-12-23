package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineState;

/**
 * Resultado de um tick.
 *
 * @param issue motivo da parada; nulo se trabalhou
 * @param usedJoules energia consumida
 * @param progress fracao do lote atual, de 0 a 1
 * @param completed lotes terminados
 */
public record MachineStep(MachineState state, MachineIssue issue, double usedJoules, double progress, int completed) {
    static MachineStep stopped(MachineIssue issue, double progress) {
        return new MachineStep(issue.state(), issue, 0.0, progress, 0);
    }
}
