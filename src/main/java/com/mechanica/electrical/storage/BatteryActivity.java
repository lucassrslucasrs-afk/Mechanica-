package com.mechanica.electrical.storage;

/** O que a bateria esta fazendo, para as luzes dela. */
public enum BatteryActivity {
    IDLE, CHARGING, GIVING,
    /** Gasta, ou fora da temperatura de trabalho: nao carrega nem entrega. */
    FAULT;

    /** Fracao da potencia maxima a partir da qual a luz acende. */
    private static final double START = 0.005;
    /** Acesa, so apaga abaixo disto: sem a folga, piscaria perto do limite. */
    private static final double STOP = 0.002;

    /** @param watts positivo entregando, negativo carregando */
    public static BatteryActivity of(double watts, double maxWatts, boolean stopped, BatteryActivity before) {
        if (stopped) {
            return FAULT;
        }
        BatteryActivity now = watts < 0.0 ? CHARGING : GIVING;
        return Math.abs(watts) >= maxWatts * (now == before ? STOP : START) ? now : IDLE;
    }
}
