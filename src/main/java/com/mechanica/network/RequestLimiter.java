package com.mechanica.network;

/**
 * Limite de pedidos de um jogador: cada pedido gasta uma ficha, e as fichas voltam com o tempo. O uso normal nunca o alcanca;
 * um cliente alterado que mande milhares de pacotes so consegue que eles sejam ignorados.
 */
public final class RequestLimiter {
    private static final double MILLIS_PER_SECOND = 1000.0;

    private final double burst;
    private final double perSecond;
    private double tokens;
    private long last;

    /**
     * @param burst quantos pedidos seguidos passam
     * @param perSecond ritmo mantido depois disso
     */
    public RequestLimiter(int burst, double perSecond, long nowMillis) {
        if (burst < 1 || !(perSecond > 0.0)) {
            throw new IllegalArgumentException("limite invalido: " + burst + ", " + perSecond);
        }
        this.burst = burst;
        this.perSecond = perSecond;
        this.tokens = burst;
        this.last = nowMillis;
    }

    /** Verdadeiro se o pedido pode ser atendido. */
    public boolean allow(long nowMillis) {
        if (nowMillis > last) {
            tokens = Math.min(burst, tokens + (nowMillis - last) / MILLIS_PER_SECOND * perSecond);
            last = nowMillis;
        }
        if (tokens < 1.0) {
            return false;
        }
        tokens -= 1.0;
        return true;
    }
}
