package com.mechanica.electrical.generator;

/**
 * Resultado de um passo de conversao de energia.
 *
 * @param inputUsedWatts potencia de entrada efetivamente consumida (W)
 * @param outputWatts potencia de saida (W)
 * @param lossWatts perdas (W): entrada usada - saida
 * @param curtailedWatts potencia de entrada disponivel que NAO foi usada por limite de operacao (W)
 */
public record ConversionResult(double inputUsedWatts, double outputWatts, double lossWatts, double curtailedWatts) {
    public static final ConversionResult NONE = new ConversionResult(0, 0, 0, 0);

    public double efficiency() {
        return inputUsedWatts > 0.0 ? outputWatts / inputUsedWatts : 0.0;
    }
}
