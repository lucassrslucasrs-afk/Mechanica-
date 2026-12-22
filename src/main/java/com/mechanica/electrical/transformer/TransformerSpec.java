package com.mechanica.electrical.transformer;

/**
 * Transformador (conversor CC-CC) com relacao de tensao e perdas.
 *
 * <p>Perdas: {@code P_perda = P_nucleo + c·P_saida²} (nucleo sempre que energizado; cobre quadratica), com
 * {@code c} tal que a eficiencia na potencia nominal seja {@code ratedEfficiency}. Logo
 * {@code P_entrada = P_saida + P_nucleo + c·P_saida²}: nao ha energia gratis nem distribuicao sem perdas.
 *
 * @param turnsRatio V_secundario / V_primario (> 0): > 1 eleva a tensao, < 1 reduz
 * @param ratedPowerWatts potencia de saida nominal (W)
 * @param ratedEfficiency eficiencia na potencia nominal, em (0, 1)
 * @param coreLossFraction perda no nucleo / potencia nominal, em [0, 1/eta - 1]
 * @param tripFactor multiplo da potencia nominal em que o transformador desliga (> 1)
 */
public record TransformerSpec(double turnsRatio, double ratedPowerWatts, double ratedEfficiency,
                              double coreLossFraction, double tripFactor) {
    public TransformerSpec {
        if (!(turnsRatio > 0.0) || !Double.isFinite(turnsRatio)) {
            throw new IllegalArgumentException("turnsRatio deve ser > 0: " + turnsRatio);
        }
        if (!(ratedPowerWatts > 0.0) || !Double.isFinite(ratedPowerWatts)) {
            throw new IllegalArgumentException("ratedPowerWatts deve ser > 0: " + ratedPowerWatts);
        }
        if (!(ratedEfficiency > 0.0 && ratedEfficiency < 1.0)) {
            throw new IllegalArgumentException("ratedEfficiency deve estar em (0, 1): " + ratedEfficiency);
        }
        if (!(coreLossFraction >= 0.0) || coreLossFraction > 1.0 / ratedEfficiency - 1.0) {
            throw new IllegalArgumentException("coreLossFraction fora de [0, " + (1.0 / ratedEfficiency - 1.0) + "]: " + coreLossFraction);
        }
        if (!(tripFactor > 1.0) || !Double.isFinite(tripFactor)) {
            throw new IllegalArgumentException("tripFactor deve ser > 1: " + tripFactor);
        }
    }

    public double coreLossWatts() {
        return coreLossFraction * ratedPowerWatts;
    }

    private double copperCoefficient() {
        double lossAtRated = ratedPowerWatts * (1.0 / ratedEfficiency - 1.0);
        return (lossAtRated - coreLossWatts()) / (ratedPowerWatts * ratedPowerWatts);
    }

    /** Potencia de entrada necessaria para entregar {@code outputWatts} (>= 0), com o transformador energizado. */
    public double inputPower(double outputWatts) {
        if (!(outputWatts >= 0.0) || !Double.isFinite(outputWatts)) {
            throw new IllegalArgumentException("outputWatts invalido: " + outputWatts);
        }
        return outputWatts + coreLossWatts() + copperCoefficient() * outputWatts * outputWatts;
    }

    public double efficiencyAt(double outputWatts) {
        double in = inputPower(outputWatts);
        return in > 0.0 ? outputWatts / in : 0.0;
    }

    public double tripPowerWatts() {
        return ratedPowerWatts * tripFactor;
    }
}
