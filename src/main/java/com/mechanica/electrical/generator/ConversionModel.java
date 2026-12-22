package com.mechanica.electrical.generator;

/**
 * Conversor generico de potencia (termica -> eletrica, quimica -> termica, mecanica -> eletrica...) com
 * perdas fixas e perdas proporcionais ao quadrado da saida, limite de potencia e limiar de partida.
 *
 * <p>Perdas: {@code P_perda = P_fixa + a·P_saida + c·P_saida²}; {@code P_entrada = P_saida + P_perda}. Parametros:
 * eficiencia na potencia nominal, fracao de perdas fixas (da potencia nominal), a parcela das perdas restantes
 * que e quadratica (1 = maquinas eletricas, perdas no cobre; 0 = maquinas termicas, perdas proporcionais) e
 * a potencia de pico.
 * Consequencias fisicas (testadas): sem entrada nao ha saida; entrada abaixo do limiar de partida ou das perdas
 * fixas nao produz nada; a eficiencia cai em cargas baixas (perdas fixas) e a saida nunca excede a entrada
 * nem o pico.
 *
 * @param ratedOutputWatts potencia de saida nominal (W, > 0)
 * @param ratedEfficiency eficiencia na potencia nominal, em (0, 1)
 * @param fixedLossFraction perdas fixas / potencia nominal, em [0, 1/eta - 1]
 * @param quadraticLossShare parcela, em [0, 1], das perdas nominais nao fixas que cresce com o quadrado da saida
 * @param peakOutputWatts potencia de saida maxima (W), >= nominal
 * @param cutInInputWatts entrada minima para partir (W, >= 0)
 */
public record ConversionModel(double ratedOutputWatts, double ratedEfficiency, double fixedLossFraction,
                              double quadraticLossShare, double peakOutputWatts, double cutInInputWatts) {

    public ConversionModel {
        if (!(ratedOutputWatts > 0.0) || !Double.isFinite(ratedOutputWatts)) {
            throw new IllegalArgumentException("ratedOutputWatts deve ser > 0: " + ratedOutputWatts);
        }
        if (!(ratedEfficiency > 0.0 && ratedEfficiency < 1.0)) {
            throw new IllegalArgumentException("ratedEfficiency deve estar em (0, 1): " + ratedEfficiency);
        }
        if (!(fixedLossFraction >= 0.0) || fixedLossFraction > 1.0 / ratedEfficiency - 1.0) {
            throw new IllegalArgumentException("fixedLossFraction fora de [0, " + (1.0 / ratedEfficiency - 1.0) + "]: " + fixedLossFraction);
        }
        if (!(quadraticLossShare >= 0.0 && quadraticLossShare <= 1.0)) {
            throw new IllegalArgumentException("quadraticLossShare fora de [0, 1]: " + quadraticLossShare);
        }
        if (!(peakOutputWatts >= ratedOutputWatts) || !Double.isFinite(peakOutputWatts)) {
            throw new IllegalArgumentException("peakOutputWatts deve ser >= nominal: " + peakOutputWatts);
        }
        if (!(cutInInputWatts >= 0.0) || !Double.isFinite(cutInInputWatts)) {
            throw new IllegalArgumentException("cutInInputWatts invalido: " + cutInInputWatts);
        }
    }

    private double fixedLoss() {
        return fixedLossFraction * ratedOutputWatts;
    }

    private double variableLossAtRated() {
        return ratedOutputWatts * (1.0 / ratedEfficiency - 1.0) - fixedLoss();
    }

    /** Coeficiente das perdas proporcionais a saida (adimensional). */
    private double linearCoefficient() {
        return (1.0 - quadraticLossShare) * variableLossAtRated() / ratedOutputWatts;
    }

    /** Coeficiente das perdas quadraticas, em 1/W. */
    private double quadraticCoefficient() {
        return quadraticLossShare * variableLossAtRated() / (ratedOutputWatts * ratedOutputWatts);
    }

    /** Entrada necessaria para produzir {@code outputWatts} (>= 0). Zero se a saida e zero. */
    public double inputRequired(double outputWatts) {
        if (!(outputWatts >= 0.0) || !Double.isFinite(outputWatts)) {
            throw new IllegalArgumentException("outputWatts invalido: " + outputWatts);
        }
        if (outputWatts == 0.0) {
            return 0.0;
        }
        return outputWatts * (1.0 + linearCoefficient()) + fixedLoss() + quadraticCoefficient() * outputWatts * outputWatts;
    }

    /** Eficiencia para uma dada saida (0 se a saida e zero). */
    public double efficiencyAt(double outputWatts) {
        double in = inputRequired(outputWatts);
        return in > 0.0 ? outputWatts / in : 0.0;
    }

    /** Converte a potencia de entrada disponivel. */
    public ConversionResult convert(double availableInputWatts) {
        if (!(availableInputWatts >= 0.0) || !Double.isFinite(availableInputWatts)) {
            throw new IllegalArgumentException("availableInputWatts invalido: " + availableInputWatts);
        }
        double fixed = fixedLoss();
        if (availableInputWatts <= 0.0 || availableInputWatts < cutInInputWatts || availableInputWatts <= fixed) {
            return new ConversionResult(0.0, 0.0, 0.0, availableInputWatts);
        }
        double c = quadraticCoefficient();
        double k = 1.0 + linearCoefficient();
        double out;
        if (c <= 0.0) {
            out = (availableInputWatts - fixed) / k;
        } else {
            out = (-k + Math.sqrt(k * k + 4.0 * c * (availableInputWatts - fixed))) / (2.0 * c);
        }
        out = Math.min(out, peakOutputWatts);
        double used = inputRequired(out);
        return new ConversionResult(used, out, used - out, availableInputWatts - used);
    }
}
