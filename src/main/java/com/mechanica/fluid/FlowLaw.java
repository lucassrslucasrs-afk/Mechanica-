package com.mechanica.fluid;

/**
 * Relacao entre a vazao massica de um tubo e a diferenca do potencial motor entre as pontas.
 *
 * <p>Potencial: {@code p - p_atm + rho g z} em liquidos e {@code p²} em gases (escoamento isotermico de gas ideal). Nos dois
 * casos a perda e {@code s (f L/D + K) m²} (Darcy-Weisbach), com s = 1/(2 rho A²) ou R T / A², e o atrito f depende
 * so da vazao massica. A relacao e monotona, o que garante solucao unica na rede.
 */
final class FlowLaw {
    private static final int MAX_ITERATIONS = 80;
    private static final double TOLERANCE = 1.0e-14;
    /** Diferenca relativa usada na derivada numerica. */
    private static final double DERIVATIVE_STEP = 1.0e-5;

    private final double scale;
    private final double lengthOverDiameter;
    private final double relativeRoughness;
    private final double minor;
    private final double reynoldsPerFlow;
    private final double laminar;
    private final boolean oneWay;
    private final double pumpLift;
    private final double pumpQuadratic;

    /** @param opening abertura da valvula em (0, 1] @param pumpSpeed fracao da rotacao nominal da bomba (>= 0) */
    FlowLaw(PipeSpec pipe, FluidProperties fluid, double kelvin, double opening, double pumpSpeed) {
        double area = pipe.areaM2();
        this.scale = fluid.isGas() ? fluid.specificGasConstant() * kelvin / (area * area)
                : 1.0 / (2.0 * fluid.density() * area * area);
        this.lengthOverDiameter = pipe.lengthMeters() / pipe.diameterMeters();
        this.relativeRoughness = pipe.roughnessMeters() / pipe.diameterMeters();
        // orificio com a fracao aberta da secao; zero quando totalmente aberta
        this.minor = pipe.minorLoss() + 1.0 / (opening * opening) - 1.0;
        this.reynoldsPerFlow = 4.0 / (Math.PI * pipe.diameterMeters() * fluid.viscosity());
        this.laminar = scale * 64.0 / reynoldsPerFlow * lengthOverDiameter;
        this.oneWay = pipe.oneWay();
        PumpSpec pump = pipe.pump();
        this.pumpLift = pump == null ? 0.0 : pump.maxPressurePa() * pumpSpeed * pumpSpeed;
        double maxMassFlow = pump == null ? 1.0 : pump.maxFlowM3PerS() * fluid.density();
        this.pumpQuadratic = pump == null ? 0.0 : pump.maxPressurePa() / (maxMassFlow * maxMassFlow);
    }

    double reynolds(double massFlow) {
        return Math.abs(massFlow) * reynoldsPerFlow;
    }

    /** Fator de atrito de Darcy, por Churchill (1977): laminar, transicao e turbulento numa expressao continua. */
    static double frictionFactor(double reynolds, double relativeRoughness) {
        if (reynolds < 1.0) {
            return 64.0 / reynolds;
        }
        double a = 2.457 * Math.log(1.0 / (Math.pow(7.0 / reynolds, 0.9) + 0.27 * relativeRoughness));
        double b = 37530.0 / reynolds;
        double l = 8.0 / reynolds;
        return 8.0 * Math.pow(pow12(l) + Math.pow(pow16(a) + pow16(b), -1.5), 1.0 / 12.0);
    }

    private static double pow12(double x) {
        double x4 = x * x * x * x;
        return x4 * x4 * x4;
    }

    private static double pow16(double x) {
        double x4 = x * x * x * x;
        return x4 * x4 * x4 * x4;
    }

    /** Perda (positiva) para a vazao x >= 0; {@code quadratic} soma a queda da curva da bomba. */
    private double loss(double x, double quadratic) {
        double re = x * reynoldsPerFlow;
        double wall = re < 1.0 ? laminar * x : scale * frictionFactor(re, relativeRoughness) * lengthOverDiameter * x * x;
        return wall + (scale * minor + quadratic) * x * x;
    }

    /** Ganho de pressao da bomba na vazao dada (Pa). */
    double pumpGain(double massFlow) {
        return pumpLift - (massFlow > 0.0 ? pumpQuadratic * massFlow * massFlow : 0.0);
    }

    /** Vazao (kg/s) para a diferenca de potencial {@code from - to}. */
    double flow(double difference) {
        double drive = difference + pumpLift;
        if (drive == 0.0 || (oneWay && drive < 0.0)) {
            return 0.0;
        }
        double quadratic = drive > 0.0 ? pumpQuadratic : 0.0;
        double target = Math.abs(drive);
        double low = 0.0;
        double high = target / laminar; // a perda real nunca e menor que a laminar
        double square = scale * minor + quadratic;
        if (square > 0.0) {
            high = Math.min(high, Math.sqrt(target / square));
        }
        high *= 1.0 + 1.0e-9;
        double x = high;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            double excess = loss(x, quadratic) - target;
            if (excess > 0.0) {
                high = x;
            } else {
                low = x;
            }
            double next = x - excess / lossSlope(x, quadratic);
            if (!(next > low && next < high)) {
                next = 0.5 * (low + high);
            }
            if (Math.abs(next - x) <= TOLERANCE * x) {
                x = next;
                break;
            }
            x = next;
        }
        return drive > 0.0 ? x : -x;
    }

    /** Derivada da vazao em relacao a diferenca de potencial, dada a vazao ja calculada. */
    double slope(double difference, double massFlow) {
        if (oneWay && difference + pumpLift < 0.0) {
            return 0.0;
        }
        return 1.0 / lossSlope(Math.abs(massFlow), massFlow > 0.0 ? pumpQuadratic : 0.0);
    }

    private double lossSlope(double x, double quadratic) {
        if (x * reynoldsPerFlow < 0.5) {
            return laminar + 2.0 * (scale * minor + quadratic) * x;
        }
        double h = DERIVATIVE_STEP * x;
        return (loss(x + h, quadratic) - loss(x - h, quadratic)) / (2.0 * h);
    }
}
