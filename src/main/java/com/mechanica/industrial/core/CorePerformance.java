package com.mechanica.industrial.core;

import com.mechanica.industrial.combustion.CapacityClass;

/** Quanto o nucleo entrega. Saida no eixo com o mesmo redutor e regulador das turbinas montadas, ou nos cabos. */
public final class CorePerformance {
    /** O que cada conversor passa para a saida (W). */
    public static final double CONVERTER_WATTS = 100_000.0;
    /** Calor que cada refrigeracao avancada tira (W). */
    public static final double COOLING_WATTS = 60_000.0;
    /** Nivel de potencia minimo que o controle aceita. */
    public static final double MIN_LEVEL = 0.1;

    private CorePerformance() {}

    /** Potencia tirada do combustivel a 100%, sem contar a refrigeracao (W). */
    static double rawInput(CoreLayout l) {
        return l.kind() == null ? 0.0 : l.cores() * l.kind().watts();
    }

    public static int convertersNeeded(CoreLayout l) {
        return (int) Math.ceil(rawInput(l) * (l.kind() == null ? 0.0 : l.kind().efficiency()) / CONVERTER_WATTS - 1e-9);
    }

    /** Calor a plena carga (W): o que nao vira saida. */
    public static double heatWatts(CoreLayout l) {
        return rawInput(l) * (1.0 - l.kind().efficiency());
    }

    public static int coolingShort(CoreLayout l) {
        return Math.max(0, (int) Math.ceil(heatWatts(l) / COOLING_WATTS - 1e-9) - l.count(CorePart.COOLING));
    }

    /** Fracao liberada pela refrigeracao: sem o bastante, o nucleo roda mais baixo. */
    public static double coolingLimit(CoreLayout l) {
        double heat = heatWatts(l);
        return heat <= 0.0 ? 1.0 : Math.clamp(COOLING_WATTS * l.count(CorePart.COOLING) / heat, 0.0, 1.0);
    }

    /** Potencia tirada do combustivel nesse nivel (W). */
    public static double inputWatts(CoreLayout l, double level) {
        return rawInput(l) * coolingLimit(l) * Math.clamp(level, MIN_LEVEL, 1.0);
    }

    /** Saida nominal a 100% (W). */
    public static double outputWatts(CoreLayout l) {
        return inputWatts(l, 1.0) * l.kind().efficiency();
    }

    public static double stabilizersNeeded(CoreLayout l) {
        return l.cores() * l.kind().stabilizersPerCore();
    }

    /** Quanto tempo um item de combustivel dura a plena carga (s). */
    public static double secondsPerItem(CoreLayout l) {
        double input = inputWatts(l, 1.0);
        return input <= 0.0 ? Double.POSITIVE_INFINITY : l.kind().joulesPerItem() / input;
    }

    public static CapacityClass capacity(CoreLayout l) {
        return CapacityClass.of(outputWatts(l), l.cores());
    }
}
