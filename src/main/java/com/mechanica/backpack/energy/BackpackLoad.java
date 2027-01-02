package com.mechanica.backpack.energy;

/**
 * Os equipamentos eletricos da mochila e quanto cada um gasta. O controlador vem sempre primeiro (sem ele nada liga); os outros
 * seguem a prioridade escolhida pelo jogador.
 */
public enum BackpackLoad {
    /** Controlador eletrico: medicao, protecao e distribuicao. */
    CONTROLLER,
    /** Lanterna mecanica: 4, 8 ou 16 W conforme a intensidade. */
    LANTERN,
    /** Magnetizador: bobina de 10 W mais 1,6 W por bloco de raio (25 blocos, 50 W). */
    MAGNET;

    public static final double CONTROLLER_WATTS = 3.0;
    public static final double MAGNET_BASE_WATTS = 10.0;
    public static final double MAGNET_WATTS_PER_BLOCK = 1.6;
    public static final int MAGNET_MAX_RADIUS = 25;

    public int bit() {
        return 1 << ordinal();
    }

    /** Potencia da lanterna por nivel (1 a 3). */
    public static double lanternWatts(int level) {
        return switch (Math.clamp(level, 1, 3)) {
            case 1 -> 4.0;
            case 2 -> 8.0;
            default -> 16.0;
        };
    }

    /** Nivel de luz da lanterna por nivel (1 a 3). */
    public static int lanternLight(int level) {
        return switch (Math.clamp(level, 1, 3)) {
            case 1 -> 9;
            case 2 -> 12;
            default -> 15;
        };
    }

    public static double magnetWatts(int radius) {
        return MAGNET_BASE_WATTS + MAGNET_WATTS_PER_BLOCK * Math.clamp(radius, 1, MAGNET_MAX_RADIUS);
    }
}
