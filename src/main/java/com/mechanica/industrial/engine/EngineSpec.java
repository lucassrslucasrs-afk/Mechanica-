package com.mechanica.industrial.engine;

import com.mechanica.physics.power.TorqueSource;

/**
 * Motor a combustivel solido.
 *
 * @param torque curva de torque; a potencia de entrada nominal dela e a queima maxima
 * @param idleFraction fracao da queima maxima gasta so para se manter girando
 */
public record EngineSpec(TorqueSource torque, double idleFraction) {
    /** 50 kW de combustivel (o ritmo de uma fornalha) viram ate 15 kW no eixo; ~290 RPM sem carga. */
    public static final EngineSpec STANDARD = new EngineSpec(new TorqueSource(2000.0, 30.0, 1000.0, 0.3, 50_000.0), 0.05);

    public EngineSpec {
        if (torque == null || !(idleFraction >= 0.0 && idleFraction <= 1.0)) {
            throw new IllegalArgumentException("Motor invalido");
        }
    }
}
