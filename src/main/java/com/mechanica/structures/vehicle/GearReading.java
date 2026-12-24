package com.mechanica.structures.vehicle;

/**
 * Marcha e embreagem para o painel.
 *
 * @param gear a partir de 1; 0 = sem caixa de marchas
 * @param released embreagem solta
 */
public record GearReading(int gear, boolean automatic, boolean released) {
    public static final GearReading NONE = new GearReading(0, false, false);
    private static final int MAX_GEAR = 7;
    private static final int AUTOMATIC = 8;
    private static final int RELEASED = 16;

    public GearReading {
        if (gear < 0 || gear > MAX_GEAR) {
            throw new IllegalArgumentException("Marcha invalida: " + gear);
        }
    }

    int bits() {
        return gear | (automatic ? AUTOMATIC : 0) | (released ? RELEASED : 0);
    }

    static GearReading of(int bits) {
        return new GearReading(bits & MAX_GEAR, (bits & AUTOMATIC) != 0, (bits & RELEASED) != 0);
    }
}
