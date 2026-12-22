package com.mechanica.materials.wear;

import com.mechanica.materials.strength.StructuralStatus;

/**
 * Modelo de desgaste progressivo (Modulo 09/10). Deterministico.
 *
 * <p>Taxa de desgaste (1/s):
 * <pre>
 * r = (1/vida) · carga · velocidade · f_temp · f_atrito · f_estrutural · dificuldade
 *     · (resistencia_ref / resistencia_material) / qualidade
 * </pre>
 * Carga e velocidade entram linearmente (lei de Archard: volume desgastado proporcional a carga normal
 * e distancia de deslizamento). Sem carga ou sem movimento nao ha desgaste. Os demais fatores sao
 * aproximacoes de gameplay (documentadas em docs/modulo-10-desgaste.md).
 */
public final class WearModel {
    /** Resistencia ao desgaste do material para o qual a vida de projeto e definida (ferro). */
    public static final double REFERENCE_WEAR_RESISTANCE = 0.5;
    /** Piso do indice de resistencia usado na divisao (evita taxa infinita). */
    public static final double MIN_WEAR_RESISTANCE = 0.05;
    /** Fator de atrito maximo (a seco): 1 + 4 · (1 - lubrificacao). */
    public static final double DRY_FRICTION_EXTRA = 4.0;

    private WearModel() {}

    /** 1 ate 0,5·Tmax; depois 1 + 9 x², x = (T-0,5Tmax)/(0,5Tmax) limitado a 1,5 (maximo 21,25). */
    public static double temperatureFactor(double temperatureKelvin, double maxOperatingKelvin) {
        double lo = 0.5 * maxOperatingKelvin;
        if (temperatureKelvin <= lo) {
            return 1.0;
        }
        double x = Math.min((temperatureKelvin - lo) / (maxOperatingKelvin - lo), 1.5);
        return 1.0 + 9.0 * x * x;
    }

    public static double frictionFactor(double lubrication) {
        return 1.0 + DRY_FRICTION_EXTRA * (1.0 - lubrication);
    }

    public static double structuralFactor(StructuralStatus status) {
        return switch (status) {
            case NOMINAL -> 1.0;
            case CAUTION -> 1.5;
            case CRITICAL -> 3.0;
            case FAILURE -> 5.0;
        };
    }

    /** Taxa de desgaste abrasivo em 1/s (fracao da vida consumida por segundo). */
    public static double wearRatePerSecond(WearProfile profile, WearInputs in) {
        double resistance = Math.max(in.wearResistance(), MIN_WEAR_RESISTANCE);
        return (1.0 / profile.ratedLifeSeconds())
                * in.loadRatio()
                * in.speedRatio()
                * temperatureFactor(in.temperatureKelvin(), in.maxOperatingKelvin())
                * frictionFactor(in.lubrication())
                * structuralFactor(in.structuralStatus())
                * in.difficultyMultiplier()
                * (REFERENCE_WEAR_RESISTANCE / resistance)
                / in.quality();
    }

    /** Avanca o estado em {@code dtSeconds} com as condicoes dadas (taxa constante no passo). */
    public static WearState advance(WearState state, WearProfile profile, WearInputs in, double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds invalido: " + dtSeconds);
        }
        double rate = wearRatePerSecond(profile, in);
        double wear = Math.min(1.0, state.wear() + rate * dtSeconds);
        double fatigue = Math.min(1.0, state.fatigueDamage() + in.fatigueDamageIncrement());
        double seconds = state.operatingSeconds() + (in.speedRatio() > 0.0 ? dtSeconds : 0.0);
        return new WearState(wear, fatigue, seconds);
    }

    /**
     * Diagnostico: segundos restantes ate o fim de vida por desgaste, se as condicoes atuais forem mantidas.
     * Infinito se a taxa for zero. Nao considera a fadiga (que depende do historico de tensoes).
     */
    public static double estimateRemainingSeconds(WearState state, WearProfile profile, WearInputs in) {
        double rate = wearRatePerSecond(profile, in);
        return rate <= 0.0 ? Double.POSITIVE_INFINITY : (1.0 - state.wear()) / rate;
    }

    /** Multiplicador de eficiencia/capacidade: 1 - 0,3 w² ate w < 1; 0 quando inoperante. */
    public static double efficiencyMultiplier(WearState state) {
        double w = state.effectiveWear();
        return w >= 1.0 ? 0.0 : 1.0 - 0.3 * w * w;
    }

    /** Manutencao: reduz o desgaste abrasivo (nunca abaixo de 0). A fadiga NAO e reparavel. */
    public static WearState repair(WearState state, double wearReduction) {
        if (!Double.isFinite(wearReduction) || wearReduction < 0.0) {
            throw new IllegalArgumentException("wearReduction invalido: " + wearReduction);
        }
        return new WearState(Math.max(0.0, state.wear() - wearReduction), state.fatigueDamage(), state.operatingSeconds());
    }

    /** Substituicao: componente novo (zera desgaste, fadiga e tempo de operacao). */
    public static WearState replace() {
        return WearState.NEW_COMPONENT;
    }
}
