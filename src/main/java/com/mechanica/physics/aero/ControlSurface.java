package com.mechanica.physics.aero;

/**
 * Faixa de asa cuja parte de tras se move.
 *
 * @param flapFraction parte movel da corda, em (0, 1]; 1 = superficie inteira movel
 * @param maxDeflectionRad curso para cada lado
 * @param rateRadPerS velocidade do atuador
 * @param maxHingeTorqueNm torque que o atuador aguenta; com vento forte ele nao alcanca o curso todo
 */
public record ControlSurface(WingStrip strip, double flapFraction, double maxDeflectionRad, double rateRadPerS,
                             double maxHingeTorqueNm) {
    /** Perda da teoria do perfil fino por viscosidade e fresta. */
    private static final double VISCOUS_LOSS = 0.8;
    /** Momento de charneira por radiano, em relacao a area e corda da parte movel. */
    private static final double HINGE_COEFFICIENT = 0.7;

    public ControlSurface {
        if (strip == null || !(flapFraction > 0.0 && flapFraction <= 1.0) || !(maxDeflectionRad > 0.0 && maxDeflectionRad <= 0.8)
                || !(rateRadPerS > 0.0) || !(maxHingeTorqueNm > 0.0) || !Double.isFinite(rateRadPerS + maxHingeTorqueNm)) {
            throw new IllegalArgumentException("Superficie de controle invalida");
        }
    }

    /** Quanto o angulo de ataque muda por radiano de deflexao (teoria do perfil fino). */
    public double effectiveness() {
        double theta = Math.acos(2.0 * flapFraction - 1.0);
        double ideal = 1.0 - (theta - Math.sin(theta)) / Math.PI;
        return flapFraction == 1.0 ? 1.0 : VISCOUS_LOSS * ideal;
    }

    /** Torque na charneira (N·m) para manter uma deflexao. */
    public double hingeTorque(double deflectionRad, double dynamicPressurePa) {
        double area = flapFraction * strip.surface().areaM2();
        return HINGE_COEFFICIENT * Math.abs(deflectionRad) * dynamicPressurePa * area * flapFraction * strip.chordMeters();
    }

    /** Maior deflexao possivel nesta pressao dinamica. */
    public double reachable(double dynamicPressurePa) {
        double perRadian = hingeTorque(1.0, dynamicPressurePa);
        return perRadian * maxDeflectionRad <= maxHingeTorqueNm ? maxDeflectionRad : maxHingeTorqueNm / perRadian;
    }

    /** Superficie na deflexao dada; positiva aumenta a sustentacao. */
    public LiftingSurface at(double deflectionRad) {
        return strip.surface().withAirfoil(strip.surface().airfoil().deflected(effectiveness() * deflectionRad));
    }
}
