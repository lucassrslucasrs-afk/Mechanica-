package com.mechanica.automation.sensor;

import com.mechanica.api.sensor.Quantity;
import java.util.Locale;

/** Texto curto de uma leitura, na unidade que o jogador espera. */
public final class QuantityFormat {
    private static final double CELSIUS_ZERO = 273.15;
    private static final double LITERS = 1000.0;
    private static final double KILO = 1000.0;
    private static final double PASCALS_PER_BAR = 1.0e5;
    private static final double PERCENT = 100.0;

    private QuantityFormat() {}

    /** Valor na unidade do jogador: °C, bar, kW, kJ, L/s, %; as outras ja sao as internas. */
    public static double friendly(Quantity q, double value) {
        return switch (q) {
            case TEMPERATURE -> value - CELSIUS_ZERO;
            case PRESSURE -> value / PASCALS_PER_BAR;
            case POWER, ENERGY -> value / KILO;
            case FLUID_FLOW -> value * LITERS;
            case FILL_FRACTION, POSITION -> value * PERCENT;
            case ROTATION_SPEED, TORQUE, VOLTAGE, CURRENT, ITEM_COUNT, MACHINE_STATE -> value;
        };
    }

    /** Inverso de {@link #friendly} para o que um atuador pode controlar. */
    public static double fromFriendly(Quantity q, double value) {
        return (value - friendly(q, 0.0)) / (friendly(q, 1.0) - friendly(q, 0.0));
    }

    public static String of(Quantity q, double value) {
        return switch (q) {
            case ROTATION_SPEED -> text("%.0f RPM", value);
            case TORQUE -> scaled(value, "N·m");
            case POWER -> scaled(value, "W");
            case ENERGY -> scaled(value, "J");
            case TEMPERATURE -> text("%.0f °C", friendly(q, value));
            case PRESSURE -> text("%.2f bar", friendly(q, value));
            case VOLTAGE -> scaled(value, "V");
            case CURRENT -> text("%.1f A", value);
            case FLUID_FLOW -> text("%.1f L/s", friendly(q, value));
            case FILL_FRACTION, POSITION -> text("%.0f%%", friendly(q, value));
            case ITEM_COUNT, MACHINE_STATE -> text("%.0f", value);
        };
    }

    private static String scaled(double value, String unit) {
        double size = Math.abs(value);
        return size >= 1.0e6 ? text("%.2f M" + unit, value / 1.0e6) : size >= 1.0e4 ? text("%.1f k" + unit, value / 1.0e3) : text("%.0f " + unit, value);
    }

    private static String text(String format, double value) {
        return String.format(Locale.ROOT, format, value);
    }
}
