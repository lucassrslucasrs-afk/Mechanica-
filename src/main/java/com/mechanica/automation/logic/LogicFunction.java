package com.mechanica.automation.logic;

/** O que um modulo logico faz com a entrada principal (A) e a lateral (B). */
public enum LogicFunction {
    // condicoes
    /** Liga com A e B. */
    ALL(Setting.NONE),
    /** Liga com A ou B. */
    ANY(Setting.NONE),
    /** Liga quando so uma das duas esta ligada. */
    DIFFERENT(Setting.NONE),
    // comparacoes e limites; um sinal em B substitui o ajuste
    /** Liga com A no nivel ajustado ou acima. */
    ABOVE(Setting.LEVEL),
    /** Liga com A abaixo do nivel ajustado. */
    BELOW(Setting.LEVEL),
    /** Repassa A, sem passar do nivel ajustado. */
    LIMIT(Setting.LEVEL),
    // tempo; B zera
    /** Liga depois que A fica ligada pelo tempo ajustado. */
    ON_DELAY(Setting.TIME),
    /** Continua ligado pelo tempo ajustado depois que A desliga. */
    OFF_DELAY(Setting.TIME),
    /** Cada vez que A liga, fica ligado pelo tempo ajustado. */
    PULSE(Setting.TIME),
    // estados
    /** A liga e B desliga; com as duas, desliga. */
    LATCH(Setting.NONE),
    /** Cada vez que A liga, a saida sobe um nivel; depois do ultimo volta a zero. B zera. */
    SEQUENCE(Setting.LEVEL),
    /** Repassa A so enquanto B permite. Se B cair, bloqueia ate A desligar e ligar de novo. */
    INTERLOCK(Setting.NONE);

    /** O que o ajuste significa. */
    public enum Setting { NONE, LEVEL, TIME }

    private final Setting setting;

    LogicFunction(Setting setting) {
        this.setting = setting;
    }

    public Setting setting() {
        return setting;
    }

    public LogicFunction next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
