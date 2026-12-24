package com.mechanica.structures.bearing;

/** Ate onde um mancal gira. */
public enum Travel {
    FREE(Double.POSITIVE_INFINITY),
    /** Porta, ponte levadica. */
    QUARTER(Math.PI / 2.0),
    HALF(Math.PI);

    private final double limit;

    Travel(double limit) {
        this.limit = limit;
    }

    /** Maior angulo a partir da posicao de montagem (rad). */
    public double limit() {
        return limit;
    }

    public Travel next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
