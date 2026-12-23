package com.mechanica.electrical.grid;

/** Tensoes da rede do jogo. */
public final class MainsVoltage {
    public static final double NOMINAL = 120.0;
    /** Fora desta faixa os aparelhos se desligam, para nao queimar nem trabalhar mal. */
    public static final double MIN = 80.0;
    public static final double MAX = 160.0;

    /** Aqui os aparelhos ja estao com tudo. */
    private static final double COMFORT = 105.0;

    private MainsVoltage() {}

    /** Quanto um aparelho pode pedir, de 0 a 1: menos com a rede fraca, para ela nao desabar e todos dividirem o que ha. */
    public static double foldback(double volts) {
        return Math.clamp((volts - MIN) / (COMFORT - MIN), 0.0, 1.0);
    }

    public static boolean usable(double volts) {
        return volts >= MIN && volts <= MAX;
    }
}
