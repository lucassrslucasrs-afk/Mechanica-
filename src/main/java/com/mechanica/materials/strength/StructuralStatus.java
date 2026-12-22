package com.mechanica.materials.strength;

/** Estado estrutural; a ordem (ordinal) vai do melhor ao pior. */
public enum StructuralStatus {
    /** Fator de seguranca >= 2,0. */
    NOMINAL,
    /** 1,5 <= FS < 2,0: sinal de alerta leve. */
    CAUTION,
    /** 1,0 <= FS < 1,5: sinal de alerta forte; falha iminente se a carga subir. */
    CRITICAL,
    /** FS < 1,0 (ou fadiga esgotada, ou superaquecimento total): o {@link FailureMode} se aplica. */
    FAILURE;

    public static StructuralStatus worst(StructuralStatus a, StructuralStatus b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
