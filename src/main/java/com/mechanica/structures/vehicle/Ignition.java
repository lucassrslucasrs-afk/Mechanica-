package com.mechanica.structures.vehicle;

/**
 * Partida do motor: a chave aciona o motor de arranque, que gira por um tempo ate o motor pegar. Sem combustivel ele nao pega, e um
 * motor que fica sem combustivel morre e precisa de outra partida.
 */
final class Ignition {
    private static final double BASE_SECONDS = 0.6;
    /** Motor maior demora mais: um de 900 kW leva uns 2,2 s. */
    private static final double SECONDS_PER_WATT = 1.8e-6;
    private static final double MAX_SECONDS = 3.0;
    /** Por quanto tempo o painel explica que nao pegou (s). */
    private static final double NOTICE_SECONDS = 6.0;

    private boolean running;
    /** Quanto falta para pegar (s); zero se ninguem esta dando a partida. */
    private double cranking;
    private double notice;

    boolean running() {
        return running;
    }

    boolean cranking() {
        return cranking > 0.0;
    }

    /** Verdadeiro por alguns segundos depois de nao pegar ou morrer por falta de combustivel. */
    boolean failed() {
        return notice > 0.0;
    }

    /** Sem partida: para testes. */
    void force(boolean on) {
        running = on;
        cranking = 0.0;
        notice = 0.0;
    }

    /** A chave: desliga o que gira, ou comeca a partida. @param watts potencia de todos os motores; zero = nao ha o que dar partida */
    void turnKey(double watts) {
        boolean start = !running && !cranking();
        force(start && watts == 0.0);
        cranking = start && watts > 0.0 ? crankSeconds(watts) : 0.0;
    }

    static double crankSeconds(double watts) {
        return Math.min(MAX_SECONDS, BASE_SECONDS + SECONDS_PER_WATT * watts);
    }

    /** @param fuelled ha combustivel, ou nao ha motor que precise dele */
    void tick(boolean fuelled, double seconds) {
        notice = Math.max(0.0, notice - seconds);
        boolean caught = false;
        if (cranking()) {
            cranking = Math.max(0.0, cranking - seconds);
            caught = !cranking();
        }
        if ((caught || running) && !fuelled) {
            running = false;
            notice = NOTICE_SECONDS;
        } else if (caught) {
            running = true;
        }
    }
}
