package com.mechanica.backpack.minecraft;

/** Algo que se instala nos espacos da mochila: pede uma geracao minima e pode ser unico (um por mochila). */
public interface BackpackPart {
    int minGeneration();

    /** So cabe um destes nos espacos de melhoria. */
    boolean unique();
}
