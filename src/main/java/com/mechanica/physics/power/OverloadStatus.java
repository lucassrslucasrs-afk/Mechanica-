package com.mechanica.physics.power;

/** Situacao de carga de uma fonte de torque movendo uma carga. */
public enum OverloadStatus {
    /** Sem potencia de entrada: nao ha torque. */
    UNPOWERED,
    /** O torque disponivel em omega = 0 nao vence o torque de partida: nao parte. */
    STALLED,
    /** Funciona com torque de equilibrio <= torque nominal. */
    NORMAL,
    /** Funciona, mas com torque de equilibrio acima do nominal (aquece; uso continuo e limitado). */
    OVERLOAD
}
