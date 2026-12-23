package com.mechanica.electrical.minecraft;

import com.mechanica.api.sensor.Quantity;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Leituras eletricas de um bloco, para sensores e mensagens. */
public final class Meter {
    private Meter() {}

    public static Map<Quantity, Double> read(Level level, BlockPos pos) {
        Map<Quantity, Double> out = new EnumMap<>(Quantity.class);
        if (level instanceof ServerLevel server) {
            LevelWires wires = LevelWires.get(server);
            double volts = wires.volts(pos);
            double amperes = Math.abs(wires.amperes(pos));
            out.put(Quantity.VOLTAGE, volts);
            out.put(Quantity.CURRENT, amperes);
            out.put(Quantity.POWER, volts * amperes);
        }
        return out;
    }

    /** "120 V | 50 A | 6,0 kW". */
    public static Component text(ServerLevel level, BlockPos pos) {
        Map<Quantity, Double> r = read(level, pos);
        return Component.translatable("electric.mechanica.meter", number("%.0f", r.get(Quantity.VOLTAGE)), number("%.1f", r.get(Quantity.CURRENT)),
                number("%.1f", r.get(Quantity.POWER) / 1000.0));
    }

    static String number(String format, double value) {
        return String.format(Locale.ROOT, format, value);
    }
}
