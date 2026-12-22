package com.mechanica.api.material;

/**
 * Material (vanilla ou do Mechanica). Contrato minimo; propriedades fisicas (densidade, dureza,
 * condutividades...) serao interfaces adicionais no Modulo 07.
 */
public interface IMaterial {
    String translationKey();
}
