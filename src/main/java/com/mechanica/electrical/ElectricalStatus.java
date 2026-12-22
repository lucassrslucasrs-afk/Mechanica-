package com.mechanica.electrical;

/** Situacao de um agrupamento eletricamente conectado. */
public enum ElectricalStatus {
    /** Sem fonte: tensoes nulas. */
    DEAD,
    /** Toda a demanda e atendida. */
    OK,
    /** As cargas de potencia constante pedem mais do que a rede entrega: recebem so uma fracao. */
    BROWNOUT
}
