package com.mechanica.data.validation;

import com.mechanica.data.DataCorruptionException;

/** Validacoes de dados lidos do disco/rede. Lancam {@link DataCorruptionException} com o nome do campo. */
public final class Validate {
    private Validate() {}

    public static double finite(double value, String field) throws DataCorruptionException {
        if (!Double.isFinite(value)) {
            throw new DataCorruptionException("Valor nao finito em '" + field + "': " + value);
        }
        return value;
    }

    public static double nonNegative(double value, String field) throws DataCorruptionException {
        finite(value, field);
        if (value < 0.0) {
            throw new DataCorruptionException("Valor negativo em '" + field + "': " + value);
        }
        return value;
    }

    public static double inRange(double value, double min, double max, String field) throws DataCorruptionException {
        finite(value, field);
        if (value < min || value > max) {
            throw new DataCorruptionException("Valor fora de [" + min + ", " + max + "] em '" + field + "': " + value);
        }
        return value;
    }

    public static int inRange(int value, int min, int max, String field) throws DataCorruptionException {
        if (value < min || value > max) {
            throw new DataCorruptionException("Valor fora de [" + min + ", " + max + "] em '" + field + "': " + value);
        }
        return value;
    }

    public static long inRange(long value, long min, long max, String field) throws DataCorruptionException {
        if (value < min || value > max) {
            throw new DataCorruptionException("Valor fora de [" + min + ", " + max + "] em '" + field + "': " + value);
        }
        return value;
    }
}
