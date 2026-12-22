package com.mechanica.api.structure;

/** Corpo com massa, base para estruturas moveis e veiculos (Modulos 28+). */
public interface IPhysicalBody {
    /** Massa total em kg (> 0). */
    double massKg();
}
