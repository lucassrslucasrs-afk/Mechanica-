package com.mechanica.fluid;

/**
 * Bomba centrifuga para liquidos: {@code dp = dp_max (n² - (Q/Q_max)²)}, com n a fracao da rotacao nominal.
 *
 * @param maxPressurePa ganho de pressao sem vazao, na rotacao nominal (Pa)
 * @param maxFlowM3PerS vazao sem contrapressao, na rotacao nominal (m³/s)
 * @param efficiency potencia hidraulica / potencia no eixo, em (0, 1]
 */
public record PumpSpec(double maxPressurePa, double maxFlowM3PerS, double efficiency) {
    public PumpSpec {
        FluidChecks.positive(maxPressurePa, "maxPressurePa");
        FluidChecks.positive(maxFlowM3PerS, "maxFlowM3PerS");
        if (!(efficiency > 0.0 && efficiency <= 1.0)) {
            throw new IllegalArgumentException("efficiency deve estar em (0, 1]: " + efficiency);
        }
    }
}
