package com.mechanica.physics.aero;

/**
 * Perfil de asa de envergadura finita, valido para qualquer angulo de ataque: linear antes do estol e placa plana depois,
 * com passagem suave.
 *
 * @param aspectRatio envergadura² / area
 * @param zeroLiftAngleRad angulo em que nao ha sustentacao (negativo em perfis curvos)
 * @param stallAngleRad angulo do estol, medido a partir do de sustentacao zero
 * @param minimumDrag coeficiente de arrasto de atrito
 */
public record Airfoil(double aspectRatio, double zeroLiftAngleRad, double stallAngleRad, double minimumDrag) {
    /** Eficiencia de envergadura (1 = distribuicao eliptica ideal). */
    private static final double SPAN_EFFICIENCY = 0.85;
    /** Largura da transicao para o estol (rad). */
    private static final double STALL_WIDTH = Math.toRadians(6);
    /** Arrasto de uma placa atravessada no vento. */
    private static final double BROADSIDE_DRAG = 1.8;
    private static final double MAX_CAMBER = 0.45;
    private static final double DEFLECTION_DRAG = 0.5;
    /** Parte da curvatura extra que vira mais sustentacao antes do estol. */
    private static final double DEFLECTION_LIFT = 0.6;
    /** Asa toda estragada: quanto perde de inclinacao da sustentacao e de angulo de estol, e quanto arrasto ganha. */
    private static final double TORN_LIFT = 0.7;
    private static final double TORN_STALL = 0.4;
    private static final double TORN_DRAG = 0.08;

    /** Placa plana comum, como uma asa feita de blocos. Valores representativos. */
    public static Airfoil flat(double aspectRatio) {
        return new Airfoil(aspectRatio, 0.0, Math.toRadians(12), 0.02);
    }

    /** Perfil curvo: sustenta mesmo com angulo zero. */
    public static Airfoil cambered(double aspectRatio) {
        return new Airfoil(aspectRatio, Math.toRadians(-4), Math.toRadians(17), 0.015);
    }

    public Airfoil {
        if (!(aspectRatio > 0.0) || !Double.isFinite(aspectRatio) || !(Math.abs(zeroLiftAngleRad) < 0.5)
                || !(stallAngleRad > 0.0 && stallAngleRad < 0.8) || !(minimumDrag >= 0.0) || !Double.isFinite(minimumDrag)) {
            throw new IllegalArgumentException("Perfil invalido");
        }
    }

    /**
     * Asa enflechada: so a parte do vento perpendicular ao bordo de ataque sustenta, entao ela sustenta menos por grau
     * (como uma asa mais curta) e estola mais tarde.
     *
     * @param sweepRad para tras ou para a frente, tanto faz
     */
    public Airfoil swept(double sweepRad) {
        double c = Math.cos(Math.clamp(Math.abs(sweepRad), 0.0, 1.2));
        if (c > 0.999999) {
            return this;
        }
        // inclinacao de asa enflechada (formula de Helmbold/DATCOM), devolvida como a envergadura que daria a mesma inclinacao
        double slope = 2.0 * Math.PI * aspectRatio / (2.0 + Math.sqrt(4.0 + aspectRatio * aspectRatio / (c * c)));
        return new Airfoil(2.0 * slope / (2.0 * Math.PI - slope), zeroLiftAngleRad, Math.min(0.75, stallAngleRad / c), minimumDrag);
    }

    /**
     * Asa rasgada ou torta: sustenta menos por grau, estola antes e arrasta mais.
     *
     * @param fraction parte da asa estragada, de 0 a 1
     */
    public Airfoil torn(double fraction) {
        double f = Math.clamp(fraction, 0.0, 1.0);
        return new Airfoil(aspectRatio * (1.0 - TORN_LIFT * f), zeroLiftAngleRad * (1.0 - f), Math.max(0.05, stallAngleRad * (1.0 - TORN_STALL * f)), minimumDrag + TORN_DRAG * f);
    }

    /** Coeficientes num angulo de ataque. */
    public record Coefficients(double lift, double drag, boolean stalled) {}

    /** Inclinacao da sustentacao por radiano, reduzida pela envergadura finita. */
    public double liftSlope() {
        return 2.0 * Math.PI * aspectRatio / (aspectRatio + 2.0);
    }

    /**
     * Perfil com a parte de tras defletida: a curvatura muda, e com ela o angulo de sustentacao zero.
     *
     * @param shiftRad mudanca equivalente do angulo de ataque; positiva aumenta a sustentacao
     */
    public Airfoil deflected(double shiftRad) {
        return new Airfoil(aspectRatio, Math.clamp(zeroLiftAngleRad - shiftRad, -MAX_CAMBER, MAX_CAMBER), stallAngleRad + DEFLECTION_LIFT * Math.max(0.0, shiftRad),
                minimumDrag + DEFLECTION_DRAG * shiftRad * shiftRad);
    }

    /** @param alphaRad angulo de ataque, em (-pi, pi] */
    public Coefficients at(double alphaRad) {
        double a = alphaRad - zeroLiftAngleRad;
        double past = (Math.abs(a) - stallAngleRad) / STALL_WIDTH;
        double t = Math.clamp(past, 0.0, 1.0);
        double plate = t * t * (3.0 - 2.0 * t);
        double sin = Math.sin(alphaRad);
        double lift = (1.0 - plate) * liftSlope() * a + plate * Math.sin(2.0 * alphaRad);
        double attached = minimumDrag + lift * lift / (Math.PI * SPAN_EFFICIENCY * aspectRatio);
        double drag = (1.0 - plate) * attached + plate * (minimumDrag + BROADSIDE_DRAG * sin * sin);
        return new Coefficients(lift, drag, past > 0.0);
    }
}
