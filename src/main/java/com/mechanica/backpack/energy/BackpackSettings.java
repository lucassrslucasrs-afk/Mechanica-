package com.mechanica.backpack.energy;

/**
 * O que o jogador escolheu: lanterna desligada, ligada ou automatica (acende no escuro) e a intensidade; magnetizador ligado ou
 * nao e o raio; e qual dos dois fica de pe quando a energia nao da para os dois.
 *
 * @param lantern 0 desligada, 1 ligada, 2 automatica
 * @param lanternLevel 1 a 3
 * @param magnetRadius 1 a 25 blocos
 * @param magnetFirst o magnetizador tem prioridade sobre a lanterna
 */
public record BackpackSettings(int lantern, int lanternLevel, boolean magnet, int magnetRadius, boolean magnetFirst) {
    public static final int OFF = 0;
    public static final int ON = 1;
    public static final int AUTO = 2;
    public static final BackpackSettings DEFAULT = new BackpackSettings(AUTO, 2, false, BackpackLoad.MAGNET_MAX_RADIUS, false);

    public BackpackSettings {
        lantern = Math.floorMod(lantern, 3);
        lanternLevel = Math.clamp(lanternLevel, 1, 3);
        magnetRadius = Math.clamp(magnetRadius, 1, BackpackLoad.MAGNET_MAX_RADIUS);
    }

    public BackpackSettings nextLantern() {
        return new BackpackSettings(lantern + 1, lanternLevel, magnet, magnetRadius, magnetFirst);
    }

    public BackpackSettings nextLevel() {
        return new BackpackSettings(lantern, lanternLevel % 3 + 1, magnet, magnetRadius, magnetFirst);
    }

    public BackpackSettings toggleMagnet() {
        return new BackpackSettings(lantern, lanternLevel, !magnet, magnetRadius, magnetFirst);
    }

    public BackpackSettings radius(int delta) {
        return new BackpackSettings(lantern, lanternLevel, magnet, magnetRadius + delta, magnetFirst);
    }

    public BackpackSettings swapPriority() {
        return new BackpackSettings(lantern, lanternLevel, magnet, magnetRadius, !magnetFirst);
    }

    /** Ordem em que os equipamentos sao atendidos. */
    public java.util.List<BackpackLoad> order() {
        return magnetFirst ? java.util.List.of(BackpackLoad.CONTROLLER, BackpackLoad.MAGNET, BackpackLoad.LANTERN)
                : java.util.List.of(BackpackLoad.CONTROLLER, BackpackLoad.LANTERN, BackpackLoad.MAGNET);
    }
}
