package com.mechanica.materials.strength;

/** Comportamento DEFINIDO de falha por categoria de componente (aplicado pelas maquinas/componentes). */
public enum FailureMode {
    /** Rompe: o componente e destruido (eixos, pinos, engrenagens). */
    BREAK,
    /** Escorrega: transmite no maximo o torque limite, sem destruicao imediata (correias, embreagens). */
    SLIP,
    /** Trava: bloqueia a rotacao ate reparo (rolamentos, mancais). */
    SEIZE,
    /** Vaza: perde fluido/pressao (tubulacoes, valvulas, reservatorios). */
    LEAK,
    /** Queima: perde a funcao eletrica (condutores, isoladores). */
    BURN_OUT
}
