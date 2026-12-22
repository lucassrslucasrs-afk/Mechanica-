package com.mechanica.electrical.storage;

/**
 * Especificacao de uma bateria (ou banco). Energia em J, potencia em W, tensao em V, resistencia em ohm,
 * temperatura em K. Valores de tiers sao aproximacoes de gameplay (ver {@link BatteryTier}).
 *
 * @param capacityJoules capacidade util nova
 * @param maxChargePowerWatts potencia maxima de entrada (nos terminais)
 * @param maxDischargePowerWatts potencia maxima de saida (nos terminais)
 * @param chargeEfficiency energia armazenada / energia recebida, em (0, 1]
 * @param dischargeEfficiency energia entregue / energia retirada do armazenamento, em (0, 1]
 * @param nominalVoltage tensao nominal (V)
 * @param internalResistanceOhms resistencia interna (ohm), usada pela rede eletrica
 * @param selfDischargePerSecond taxa de autodescarga (1/s, >= 0)
 * @param thermalMassJPerK massa termica (J/K, > 0)
 * @param coolingWattsPerKelvin condutancia termica com o ambiente (W/K, >= 0)
 * @param fadePerEquivalentCycle perda de capacidade por ciclo completo equivalente em temperatura normal, em [0, 1)
 * @param endOfLifeHealth saude (capacidade util / nova) em que a bateria fica inoperante, em (0, 1)
 */
public record BatterySpec(
        double capacityJoules,
        double maxChargePowerWatts,
        double maxDischargePowerWatts,
        double chargeEfficiency,
        double dischargeEfficiency,
        double nominalVoltage,
        double internalResistanceOhms,
        double selfDischargePerSecond,
        double thermalMassJPerK,
        double coolingWattsPerKelvin,
        TemperatureWindow window,
        double fadePerEquivalentCycle,
        double endOfLifeHealth) {

    public BatterySpec {
        positive(capacityJoules, "capacityJoules");
        positive(maxChargePowerWatts, "maxChargePowerWatts");
        positive(maxDischargePowerWatts, "maxDischargePowerWatts");
        efficiency(chargeEfficiency, "chargeEfficiency");
        efficiency(dischargeEfficiency, "dischargeEfficiency");
        positive(nominalVoltage, "nominalVoltage");
        nonNegative(internalResistanceOhms, "internalResistanceOhms");
        nonNegative(selfDischargePerSecond, "selfDischargePerSecond");
        positive(thermalMassJPerK, "thermalMassJPerK");
        nonNegative(coolingWattsPerKelvin, "coolingWattsPerKelvin");
        if (window == null) {
            throw new IllegalArgumentException("window obrigatoria");
        }
        if (!(fadePerEquivalentCycle >= 0.0 && fadePerEquivalentCycle < 1.0)) {
            throw new IllegalArgumentException("fadePerEquivalentCycle fora de [0, 1): " + fadePerEquivalentCycle);
        }
        if (!(endOfLifeHealth > 0.0 && endOfLifeHealth < 1.0)) {
            throw new IllegalArgumentException("endOfLifeHealth fora de (0, 1): " + endOfLifeHealth);
        }
    }

    private static void positive(double v, String n) {
        if (!(v > 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(n + " deve ser > 0 e finito: " + v);
        }
    }

    private static void nonNegative(double v, String n) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(n + " deve ser >= 0 e finito: " + v);
        }
    }

    private static void efficiency(double v, String n) {
        if (!(v > 0.0 && v <= 1.0)) {
            throw new IllegalArgumentException(n + " fora de (0, 1]: " + v);
        }
    }

    /**
     * Banco de celulas iguais: {@code series} em serie e {@code parallel} em paralelo. Tensao x series;
     * capacidade, potencias, massa termica e resfriamento x series x parallel; resistencia interna x series/parallel.
     */
    public BatterySpec bank(int series, int parallel) {
        if (series < 1 || parallel < 1) {
            throw new IllegalArgumentException("series e parallel devem ser >= 1");
        }
        double cells = (double) series * parallel;
        return new BatterySpec(capacityJoules * cells, maxChargePowerWatts * cells, maxDischargePowerWatts * cells,
                chargeEfficiency, dischargeEfficiency, nominalVoltage * series,
                internalResistanceOhms * series / parallel, selfDischargePerSecond, thermalMassJPerK * cells,
                coolingWattsPerKelvin * cells, window, fadePerEquivalentCycle, endOfLifeHealth);
    }
}
