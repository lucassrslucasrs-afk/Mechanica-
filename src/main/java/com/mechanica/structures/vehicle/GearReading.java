package com.mechanica.structures.vehicle;

/**
 * Marcha, embreagem, diferencial e freio de estacionamento para o painel.
 *
 * @param gear a partir de 1; 0 = sem caixa de marchas
 * @param released embreagem solta
 * @param locked diferencial bloqueado
 * @param parked freio de estacionamento preso
 */
public record GearReading(int gear, boolean automatic, boolean released, boolean locked, boolean parked) {
    public static final GearReading NONE = new GearReading(0, false, false);
    /** Quantos bits ocupa. */
    static final int BITS = 8;
    private static final int MAX_GEAR = 15;
    private static final int AUTOMATIC = 16;
    private static final int RELEASED = 32;
    private static final int LOCKED = 64;
    private static final int PARKED = 128;

    public GearReading {
        if (gear < 0 || gear > MAX_GEAR) {
            throw new IllegalArgumentException("Marcha invalida: " + gear);
        }
    }

    public GearReading(int gear, boolean automatic, boolean released) {
        this(gear, automatic, released, false, false);
    }

    int bits() {
        return gear | (automatic ? AUTOMATIC : 0) | (released ? RELEASED : 0) | (locked ? LOCKED : 0) | (parked ? PARKED : 0);
    }

    static GearReading of(int bits) {
        return new GearReading(bits & MAX_GEAR, (bits & AUTOMATIC) != 0, (bits & RELEASED) != 0, (bits & LOCKED) != 0, (bits & PARKED) != 0);
    }
}
