package com.mechanica.storage.bulk;

/** Sinal de comparador, com a regra dos inventarios do jogo: 0 so vazio, 15 so cheio. */
public final class ComparatorScale {
    public static final int MAX = 15;

    private ComparatorScale() {}

    public static int signal(double fraction) {
        return scaled(fraction, MAX);
    }

    /** De 0 a {@code max}. */
    public static int scaled(double fraction, int max) {
        return !(fraction > 0.0) ? 0 : fraction >= 1.0 ? max : 1 + (int) (fraction * (max - 1));
    }
}
