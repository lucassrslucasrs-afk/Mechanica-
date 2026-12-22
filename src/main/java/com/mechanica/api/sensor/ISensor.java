package com.mechanica.api.sensor;

/** Sensor que le um valor REAL de um sistema simulado (nunca um valor inventado). */
public interface ISensor {
    Quantity quantity();

    /** Valor atual na unidade padrao de {@link #quantity()}. */
    double read();
}
