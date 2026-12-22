package com.mechanica.electrical.generator;

/** Situacao operacional de um gerador. */
public enum GeneratorStatus {
    /** Eixo parado ou sem fonte de energia: sem saida. */
    IDLE,
    RUNNING,
    /** Corrente acima da nominal da armadura. */
    OVERLOAD,
    /** Velocidade acima da maxima segura. */
    OVERSPEED
}
