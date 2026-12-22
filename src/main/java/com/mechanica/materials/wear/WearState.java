package com.mechanica.materials.wear;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Estado persistente de desgaste de um componente (imutavel).
 *
 * @param wear desgaste abrasivo/de atrito em [0, 1] (0 = novo, 1 = fim de vida); reparavel
 * @param fatigueDamage dano de fadiga acumulado em [0, 1] (Modulo 09, regra de Miner); NAO reparavel
 * @param operatingSeconds tempo total em operacao (s), apenas diagnostico
 */
public record WearState(double wear, double fatigueDamage, double operatingSeconds) {
    public static final WearState NEW_COMPONENT = new WearState(0.0, 0.0, 0.0);

    public WearState {
        if (!(wear >= 0.0 && wear <= 1.0)) {
            throw new IllegalArgumentException("wear fora de [0,1]: " + wear);
        }
        if (!(fatigueDamage >= 0.0 && fatigueDamage <= 1.0)) {
            throw new IllegalArgumentException("fatigueDamage fora de [0,1]: " + fatigueDamage);
        }
        if (!(operatingSeconds >= 0.0) || !Double.isFinite(operatingSeconds)) {
            throw new IllegalArgumentException("operatingSeconds invalido: " + operatingSeconds);
        }
    }

    /** Desgaste efetivo: o pior entre desgaste abrasivo e fadiga. */
    public double effectiveWear() {
        return Math.max(wear, fatigueDamage);
    }

    public ComponentCondition condition() {
        return ComponentCondition.classify(effectiveWear());
    }

    /** Reconstroi o estado a partir de dados lidos do disco, validando-os. */
    public static WearState fromStored(double wear, double fatigueDamage, double operatingSeconds)
            throws DataCorruptionException {
        Validate.inRange(wear, 0.0, 1.0, "wear");
        Validate.inRange(fatigueDamage, 0.0, 1.0, "fatigueDamage");
        Validate.nonNegative(operatingSeconds, "operatingSeconds");
        return new WearState(wear, fatigueDamage, operatingSeconds);
    }
}
