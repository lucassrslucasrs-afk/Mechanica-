package com.mechanica.physics.aero;

/**
 * Comandos de voo, de -1 a 1.
 *
 * @param pitch positivo levanta o nariz (profundor)
 * @param roll positivo abaixa a asa direita (ailerons)
 * @param yaw positivo vira o nariz para a direita (leme)
 */
public record PilotInput(double pitch, double roll, double yaw) {
    public static final PilotInput NEUTRAL = new PilotInput(0, 0, 0);

    public PilotInput {
        if (!(Math.abs(pitch) <= 1.0) || !(Math.abs(roll) <= 1.0) || !(Math.abs(yaw) <= 1.0)) {
            throw new IllegalArgumentException("Comandos devem estar em [-1, 1]: " + pitch + ", " + roll + ", " + yaw);
        }
    }

    static PilotInput clamped(double pitch, double roll, double yaw) {
        return new PilotInput(Math.clamp(pitch, -1.0, 1.0), Math.clamp(roll, -1.0, 1.0), Math.clamp(yaw, -1.0, 1.0));
    }
}
