package com.mechanica.physics.power;

/**
 * Ponto de operacao em regime permanente.
 *
 * @param omega velocidade de equilibrio (rad/s)
 * @param torque torque transmitido no equilibrio (N·m)
 * @param mechanicalPowerWatts T x omega (W)
 * @param inputPowerWatts potencia de entrada consumida = mecanica / eficiencia (W)
 * @param overloadRatio torque / torque nominal (> 1 = sobrecarga)
 * @param startMargin torque disponivel na partida / torque de partida exigido (< 1 = nao parte)
 */
public record OperatingPoint(
        double omega,
        double torque,
        double mechanicalPowerWatts,
        double inputPowerWatts,
        OverloadStatus status,
        double overloadRatio,
        double startMargin) {}
