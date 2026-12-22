package com.mechanica.electrical.storage;

/**
 * Resultado de um passo.
 *
 * @param newState estado apos o passo
 * @param acceptedPowerWatts potencia efetivamente trocada: positiva = entregue (descarga), negativa = absorvida (carga)
 * @param lossWatts perdas quimicas/de conversao no passo (W), viram calor
 * @param limit motivo de a potencia aceita ser menor que a pedida
 */
public record BatteryStep(BatteryState newState, double acceptedPowerWatts, double lossWatts, BatteryLimit limit) {}
