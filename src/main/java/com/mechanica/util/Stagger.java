package com.mechanica.util;

/**
 * Espalha tarefas periodicas pelos ticks. Sem isto, cem blocos que trabalham a cada segundo trabalhariam todos no mesmo tick, e o
 * jogo engasgaria uma vez por segundo. Cada bloco continua com o mesmo intervalo; so o instante muda de um para outro.
 */
public final class Stagger {
    private static final long MIX = 0x9E3779B97F4A7C15L;

    private Stagger() {}

    /** Atraso proprio de um bloco, de 0 a {@code interval - 1}. @param seed numero que identifica o bloco, como a posicao */
    public static int phase(long seed, int interval) {
        long h = seed * MIX;
        return (int) Math.floorMod(h ^ h >>> 32, (long) interval);
    }

    /** Verdadeiro uma vez a cada {@code interval} ticks. */
    public static boolean due(long tick, int interval, long seed) {
        return Math.floorMod(tick + phase(seed, interval), interval) == 0;
    }
}
