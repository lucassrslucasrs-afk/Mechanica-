package com.mechanica.physics.buoyancy;

/**
 * Material do envelope.
 *
 * @param skinKgPerBlock massa de um bloco de envelope: e um tecido esticado, nao um bloco macico
 * @param heatLossWPerM2K perda de calor pela pele
 * @param maxOverpressurePa pressao acima da externa que um envelope fechado segura antes de a valvula abrir
 */
public record EnvelopeSpec(double skinKgPerBlock, double heatLossWPerM2K, double maxOverpressurePa) {
    /** Tecido impermeavel, na faixa dos dirigiveis reais. */
    public static final EnvelopeSpec CANVAS = new EnvelopeSpec(0.5, 5.0, 500.0);

    public EnvelopeSpec {
        if (!(skinKgPerBlock > 0.0) || !(heatLossWPerM2K >= 0.0) || !(maxOverpressurePa >= 0.0)
                || !Double.isFinite(skinKgPerBlock + heatLossWPerM2K + maxOverpressurePa)) {
            throw new IllegalArgumentException("Envelope invalido");
        }
    }
}
