package com.mechanica.materials.wear;

import com.mechanica.materials.strength.StructuralStatus;

/**
 * Condicoes operacionais instantaneas de um componente.
 *
 * @param loadRatio carga / carga nominal (>= 0)
 * @param speedRatio velocidade / velocidade nominal (>= 0); proporcional a distancia de deslizamento
 * @param temperatureKelvin temperatura do componente (K, > 0)
 * @param maxOperatingKelvin temperatura maxima operacional do material (K, > 0)
 * @param lubrication 1 = totalmente lubrificado, 0 = a seco (atrito maximo)
 * @param quality qualidade do componente em [0,25; 4]; 1 = padrao; 2 = vida dupla
 * @param wearResistance indice de resistencia ao desgaste do material em [0, 1] (Modulo 07)
 * @param structuralStatus estado estrutural (Modulo 09): operar sob estresse acelera o desgaste
 * @param difficultyMultiplier multiplicador de dificuldade (SimulationDifficulty.wearMultiplier), em (0, 10]
 * @param fatigueDamageIncrement dano de fadiga ocorrido neste passo (>= 0), calculado por StrengthCalculator
 */
public record WearInputs(
        double loadRatio,
        double speedRatio,
        double temperatureKelvin,
        double maxOperatingKelvin,
        double lubrication,
        double quality,
        double wearResistance,
        StructuralStatus structuralStatus,
        double difficultyMultiplier,
        double fatigueDamageIncrement) {

    public WearInputs {
        requireFinite(loadRatio >= 0.0, "loadRatio", loadRatio);
        requireFinite(speedRatio >= 0.0, "speedRatio", speedRatio);
        requireFinite(temperatureKelvin > 0.0, "temperatureKelvin", temperatureKelvin);
        requireFinite(maxOperatingKelvin > 0.0, "maxOperatingKelvin", maxOperatingKelvin);
        requireFinite(lubrication >= 0.0 && lubrication <= 1.0, "lubrication", lubrication);
        requireFinite(quality >= 0.25 && quality <= 4.0, "quality", quality);
        requireFinite(wearResistance >= 0.0 && wearResistance <= 1.0, "wearResistance", wearResistance);
        requireFinite(difficultyMultiplier > 0.0 && difficultyMultiplier <= 10.0, "difficultyMultiplier", difficultyMultiplier);
        requireFinite(fatigueDamageIncrement >= 0.0, "fatigueDamageIncrement", fatigueDamageIncrement);
        if (structuralStatus == null) {
            throw new IllegalArgumentException("structuralStatus obrigatorio");
        }
    }

    private static void requireFinite(boolean valid, String name, double value) {
        if (!valid || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " invalido: " + value);
        }
    }

    /** Condicoes nominais de referencia (taxa de desgaste = 1 / vida de projeto). */
    public static WearInputs nominal(double maxOperatingKelvin) {
        return new WearInputs(1.0, 1.0, 293.15, maxOperatingKelvin, 1.0, 1.0,
                WearModel.REFERENCE_WEAR_RESISTANCE, StructuralStatus.NOMINAL, 1.0, 0.0);
    }
}
