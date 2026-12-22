package com.mechanica.thermal.combustion;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;

/**
 * Estado persistente da fornalha.
 *
 * @param kind combustivel em uso; nulo se vazia
 * @param remainingJoules energia que resta do item em uso (0 se vazia)
 * @param cutOff verdadeiro se a protecao de temperatura esta atuando
 */
public record FireboxState(FuelKind kind, double remainingJoules, boolean cutOff) {
    public static final double MAX_STORED_JOULES = 1.0e15;
    public static final FireboxState EMPTY = new FireboxState(null, 0.0, false);

    public FireboxState {
        if (!(remainingJoules >= 0.0 && remainingJoules <= MAX_STORED_JOULES) || (kind == null) != (remainingJoules == 0.0)) {
            throw new IllegalArgumentException("Estado de fornalha invalido: " + kind + ", " + remainingJoules);
        }
    }

    /** @param kindName nome de {@link FuelKind}, ou vazio */
    public static FireboxState fromStored(String kindName, double remainingJoules, boolean cutOff)
            throws DataCorruptionException {
        Validate.inRange(remainingJoules, 0.0, MAX_STORED_JOULES, "remainingJoules");
        if (kindName.isEmpty() != (remainingJoules == 0.0)) {
            throw new DataCorruptionException("Combustivel e energia restante incoerentes");
        }
        if (kindName.isEmpty()) {
            return new FireboxState(null, 0.0, cutOff);
        }
        for (FuelKind k : FuelKind.values()) {
            if (k.name().equals(kindName)) {
                return new FireboxState(k, remainingJoules, cutOff);
            }
        }
        throw new DataCorruptionException("Combustivel desconhecido: '" + kindName + "'");
    }
}
