package com.mechanica.mechanical;

/**
 * Giro para desenhar: de um angulo conhecido, segue na mesma rotacao ate chegar outro aviso.
 *
 * @param angle angulo no instante {@code tick} (rad); nao volta a zero a cada volta, para poder ser multiplicado
 * @param tick instante do jogo
 * @param omega rotacao (rad/s)
 */
public record Spin(double angle, long tick, double omega) {
    public static final Spin REST = new Spin(0.0, 0L, 0.0);
    private static final double TICKS_PER_SECOND = 20.0;
    /** Diferenca de rotacao que ninguem percebe olhando. */
    private static final double TOLERANCE = 0.05;
    /** Mais lento que isto (rad/s) conta como parado. */
    private static final double STILL = 0.01;

    public Spin {
        if (!Double.isFinite(angle) || !Double.isFinite(omega)) {
            throw new IllegalArgumentException("Giro invalido: " + angle + ", " + omega);
        }
    }

    /** Angulo num instante (ticks, com fracao). */
    public double angleAt(double time) {
        return angle + omega * (time - tick) / TICKS_PER_SECOND;
    }

    public boolean differsFrom(double rate) {
        double now = settled(rate);
        return (now == 0.0) != (omega == 0.0) || Math.abs(now - omega) > TOLERANCE * Math.max(Math.abs(now), Math.abs(omega));
    }

    /** Mesma posicao no instante dado, com outra rotacao: nada pula na tela. */
    public Spin withRate(double rate, long now) {
        return new Spin(angleAt(now), now, settled(rate));
    }

    private static double settled(double rate) {
        return Double.isFinite(rate) && Math.abs(rate) >= STILL ? rate : 0.0;
    }
}
