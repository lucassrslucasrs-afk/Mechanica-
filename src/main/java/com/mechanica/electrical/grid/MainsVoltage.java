package com.mechanica.electrical.grid;

/** Tensoes da rede do jogo. */
public final class MainsVoltage {
    public static final double NOMINAL = 120.0;
    /** Fora desta faixa os aparelhos se desligam, para nao queimar nem trabalhar mal. */
    public static final double MIN = 80.0;
    public static final double MAX = 160.0;

    /** Quantas vezes a alta tensao e a comum. */
    public static final double HIGH_RATIO = 4.0;
    /** Acima disto (V) a rede e de alta tensao. */
    private static final double HIGH_FROM = 2.0 * NOMINAL;

    /** Aqui os aparelhos ja estao com tudo. */
    static final double COMFORT = 105.0;

    private MainsVoltage() {}

    /** Quanto um aparelho pode pedir, de 0 a 1: menos com a rede fraca, para ela nao desabar e todos dividirem o que ha. */
    public static double foldback(double volts) {
        return Math.clamp((volts - MIN) / (COMFORT - MIN), 0.0, 1.0);
    }

    /** Para aparelhos que aceitam as duas redes: a tensao que esta corresponderia na comum. */
    public static double onCommonScale(double volts) {
        return volts > HIGH_FROM ? volts / HIGH_RATIO : volts;
    }

    public static boolean usable(double volts) {
        return volts >= MIN && volts <= MAX;
    }
}
