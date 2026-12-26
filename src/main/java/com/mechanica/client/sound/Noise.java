package com.mechanica.client.sound;

import java.util.Locale;

/**
 * Som continuo de um tipo de peca. O volume e o tom acompanham o ritmo dela; parada, nao faz barulho.
 *
 * <p>Nos motores de veiculo o ritmo ja vem de 0 a 1; nas helices e a velocidade da ponta das pas (m/s); nas rodas e nas esteiras, m/s; no
 * resto, rad/s.
 */
public enum Noise {
    ENGINE_COMPACT(1.0, 0.75, 1.7, 0.9, 40, 3),
    ENGINE(1.0, 0.7, 1.7, 1.0, 48, 3),
    ENGINE_HEAVY(1.0, 0.7, 1.7, 1.0, 64, 3),
    ENGINE_ELECTRIC(1.0, 0.6, 1.8, 0.8, 32, 3),
    JET(1.0, 0.55, 1.5, 1.0, 96, 3),
    PLASMA(1.0, 0.6, 1.4, 0.9, 64, 3),
    PROPELLER(150.0, 0.55, 1.5, 0.9, 64, 4),
    WAKE(40.0, 0.6, 1.4, 0.7, 40, 2),
    ROLLING(25.0, 0.6, 1.5, 0.6, 24, 2),
    FUEL_ENGINE(27.0, 0.6, 1.2, 0.32, 20, 3),
    GEARS(27.0, 0.6, 1.3, 0.28, 10, 3),
    TURBINE(25.0, 0.5, 1.15, 0.42, 24, 2),
    ELECTRIC(27.0, 0.6, 1.1, 0.32, 14, 3),
    PUMP(25.0, 0.6, 1.2, 0.4, 14, 2),
    CRUSHING(27.0, 0.75, 1.15, 0.36, 18, 3),
    CUTTING(27.0, 0.75, 1.2, 0.28, 18, 3),
    MIXING(27.0, 0.75, 1.15, 0.32, 16, 2),
    BELT(2.0, 0.75, 1.4, 0.22, 10, 3);

    /** Volume no ritmo mais lento, em relacao ao do ritmo normal. */
    private static final double SLOW_VOLUME = 0.55;
    /** Ate esta parte do ritmo normal o som ainda esta nascendo, para nao comecar num estalo. */
    private static final double FADE_IN = 0.05;
    /** Abaixo desta parte do ritmo normal ninguem ouviria. */
    private static final double INAUDIBLE = 0.01;

    private final double rated;
    private final double low;
    private final double high;
    private final double loudness;
    private final int range;
    private final int voices;

    /**
     * @param rated ritmo normal
     * @param low tom quase parado
     * @param high tom no ritmo normal
     * @param loudness volume no ritmo normal, de 0 a 1
     * @param range ate onde se ouve (blocos)
     * @param voices quantas pecas tocam ao mesmo tempo; as mais longe se calam
     */
    Noise(double rated, double low, double high, double loudness, int range, int voices) {
        this.rated = rated;
        this.low = low;
        this.high = high;
        this.loudness = loudness;
        this.range = range;
        this.voices = voices;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int range() {
        return range;
    }

    int voices() {
        return voices;
    }

    private double pace(double rate) {
        return Double.isFinite(rate) ? Math.min(1.0, Math.abs(rate) / rated) : 0.0;
    }

    /** Quantas vezes mais agudo que a gravacao; sempre no que o jogo aceita (0,5 a 2). */
    double pitch(double rate) {
        return low + (high - low) * pace(rate);
    }

    /** De 0 a 1. */
    double volume(double rate) {
        double p = pace(rate);
        return p < INAUDIBLE ? 0.0 : loudness * (SLOW_VOLUME + (1.0 - SLOW_VOLUME) * p) * Math.min(1.0, p / FADE_IN);
    }
}
