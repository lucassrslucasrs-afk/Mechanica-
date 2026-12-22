package com.mechanica.thermal.transfer;

/**
 * Situacao de um agrupamento de corpos ligados.
 *
 * @param bodies numero de corpos
 * @param heatInputWatts calor gerado nas fontes
 * @param heatLossWatts calor que sai para ambientes e reservatorios (negativo = entra)
 * @param minKelvin menor temperatura
 * @param maxKelvin maior temperatura
 * @param settled verdadeiro se ja esta em regime e nao consome processamento
 */
public record ThermalClusterReport(int bodies, double heatInputWatts, double heatLossWatts,
                                   double minKelvin, double maxKelvin, boolean settled) {
    /** Taxa de acumulo de energia no agrupamento (W). */
    public double storageRateWatts() {
        return heatInputWatts - heatLossWatts;
    }
}
