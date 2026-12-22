package com.mechanica.mechanical;

/** Situacao de um agrupamento de componentes mecanicamente acoplados (conectados por ligacoes engatadas). */
public enum ClusterStatus {
    /** Sem fonte de torque: nada gira. */
    IDLE,
    /** Ha fontes, mas nenhuma tem potencia de entrada. */
    UNPOWERED,
    /** Razoes de transmissao inconsistentes em um circuito fechado (ex.: engrenagens em triangulo): travado. */
    JAMMED,
    /** O torque das fontes na partida nao vence a resistencia estatica das cargas. */
    STALLED,
    NORMAL,
    /** Alguma fonte opera acima do seu torque nominal. */
    OVERLOAD
}
