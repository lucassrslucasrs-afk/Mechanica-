package com.mechanica.fluid;

/**
 * Leitura de um tubo. Vazoes positivas no sentido da ligacao.
 *
 * @param pressureDropPa pressao na entrada menos na saida (Pa); negativa se a bomba ou o desnivel aumentam a pressao
 * @param pumpWatts potencia que a bomba exige no eixo (0 sem bomba)
 * @param overpressure verdadeiro se alguma ponta passou da pressao maxima do tubo
 */
public record PipeState(double massFlowKgPerS, double volumeFlowM3PerS, double velocityMPerS, double reynolds,
                        double pressureDropPa, double pumpWatts, boolean overpressure) {}
