package com.mechanica.fluid;

/**
 * Trecho de tubo de secao circular. Um trecho reto de varios blocos deve ser UM tubo com o comprimento somado.
 *
 * @param lengthMeters comprimento (m)
 * @param diameterMeters diametro interno (m)
 * @param roughnessMeters rugosidade absoluta da parede (m)
 * @param minorLoss soma dos coeficientes de perda localizada: curvas, entrada, saida (>= 0)
 * @param maxPressurePa pressao absoluta maxima suportada (Pa)
 * @param oneWay valvula de retencao: so deixa passar no sentido da ligacao
 * @param pump bomba no trecho, empurrando no sentido da ligacao; nulo se nao ha
 */
public record PipeSpec(double lengthMeters, double diameterMeters, double roughnessMeters, double minorLoss,
                       double maxPressurePa, boolean oneWay, PumpSpec pump) {
    public PipeSpec {
        FluidChecks.positive(lengthMeters, "lengthMeters");
        FluidChecks.positive(diameterMeters, "diameterMeters");
        FluidChecks.nonNegative(roughnessMeters, "roughnessMeters");
        FluidChecks.nonNegative(minorLoss, "minorLoss");
        FluidChecks.positive(maxPressurePa, "maxPressurePa");
        if (roughnessMeters >= 0.5 * diameterMeters) {
            throw new IllegalArgumentException("Rugosidade maior que o raio");
        }
    }

    public static PipeSpec plain(double lengthMeters, double diameterMeters, double roughnessMeters, double maxPressurePa) {
        return new PipeSpec(lengthMeters, diameterMeters, roughnessMeters, 0.0, maxPressurePa, false, null);
    }

    public PipeSpec withCheckValve() {
        return new PipeSpec(lengthMeters, diameterMeters, roughnessMeters, minorLoss, maxPressurePa, true, pump);
    }

    public PipeSpec withPump(PumpSpec p) {
        return new PipeSpec(lengthMeters, diameterMeters, roughnessMeters, minorLoss, maxPressurePa, oneWay, p);
    }

    public double areaM2() {
        return Math.PI * diameterMeters * diameterMeters / 4.0;
    }
}
