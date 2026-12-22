package com.mechanica.physics.rotation;

/** Sentido de rotacao em torno de um eixo (regra da mao direita; ver {@link Rotation}). */
public enum RotationSense {
    /** omega > 0: anti-horario vista da extremidade positiva do eixo. */
    POSITIVE,
    /** omega < 0: horario vista da extremidade positiva do eixo. */
    NEGATIVE,
    STOPPED;

    public static RotationSense of(double omega) {
        if (omega > 0.0) {
            return POSITIVE;
        }
        return omega < 0.0 ? NEGATIVE : STOPPED;
    }

    public RotationSense reversed() {
        return switch (this) {
            case POSITIVE -> NEGATIVE;
            case NEGATIVE -> POSITIVE;
            case STOPPED -> STOPPED;
        };
    }
}
