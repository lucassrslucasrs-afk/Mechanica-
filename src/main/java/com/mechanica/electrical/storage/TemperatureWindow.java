package com.mechanica.electrical.storage;

/**
 * Janela de temperatura de operacao de uma bateria (K). Potencia plena entre {@code fullPowerFrom} e
 * {@code fullPowerUntil}; cai linearmente a zero em {@code coldCutoff} e em {@code hotCutoff}, onde a bateria
 * se desliga (protecao).
 */
public record TemperatureWindow(double coldCutoffKelvin, double fullPowerFromKelvin, double fullPowerUntilKelvin,
                                double hotCutoffKelvin) {
    public TemperatureWindow {
        if (!(coldCutoffKelvin > 0.0 && coldCutoffKelvin < fullPowerFromKelvin
                && fullPowerFromKelvin <= fullPowerUntilKelvin && fullPowerUntilKelvin < hotCutoffKelvin)
                || !Double.isFinite(hotCutoffKelvin)) {
            throw new IllegalArgumentException("Janela invalida: 0 < frio < inicio <= fim < quente");
        }
    }

    /** Fator de potencia permitida, em [0, 1]. */
    public double powerFactor(double temperatureKelvin) {
        if (temperatureKelvin <= coldCutoffKelvin || temperatureKelvin >= hotCutoffKelvin) {
            return 0.0;
        }
        if (temperatureKelvin < fullPowerFromKelvin) {
            return (temperatureKelvin - coldCutoffKelvin) / (fullPowerFromKelvin - coldCutoffKelvin);
        }
        if (temperatureKelvin > fullPowerUntilKelvin) {
            return (hotCutoffKelvin - temperatureKelvin) / (hotCutoffKelvin - fullPowerUntilKelvin);
        }
        return 1.0;
    }

    /** Multiplicador de envelhecimento: 1 ate o fim da faixa plena; 1 + 9 x² ate 10 no corte quente. */
    public double agingFactor(double temperatureKelvin) {
        if (temperatureKelvin <= fullPowerUntilKelvin) {
            return 1.0;
        }
        double x = Math.min(1.0, (temperatureKelvin - fullPowerUntilKelvin) / (hotCutoffKelvin - fullPowerUntilKelvin));
        return 1.0 + 9.0 * x * x;
    }
}
