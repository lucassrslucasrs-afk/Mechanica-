package com.mechanica.automation.actuator;

import com.mechanica.mechanical.grid.Transmission;

/** Relacoes do variador de velocidade: 16 marchas, uma por nivel de redstone, de x0,25 a x3,36. */
public final class SpeedRatio {
    public static final int LAST_GEAR = 15;
    /** Marcha em que a saida gira igual a entrada. */
    public static final int DIRECT_GEAR = 8;
    /** Marchas para dobrar a velocidade. */
    private static final double GEARS_PER_DOUBLING = 4.0;
    private static final double EFFICIENCY = 0.95;

    private SpeedRatio() {}

    public static int gear(double position) {
        return (int) Math.round(position * LAST_GEAR);
    }

    public static double position(int gear) {
        return (double) gear / LAST_GEAR;
    }

    public static double ratio(int gear) {
        return Math.pow(2.0, (gear - DIRECT_GEAR) / GEARS_PER_DOUBLING);
    }

    public static Transmission transmission(double position) {
        return new Transmission(ratio(gear(position)), EFFICIENCY, true);
    }
}
