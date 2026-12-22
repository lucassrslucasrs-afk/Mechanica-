package com.mechanica.thermal.combustion;

/** O que a fornalha esta fazendo, ou por que nao queima. */
public enum FireboxStatus {
    /** Alimentacao fechada. */
    OFF,
    NO_FUEL,
    /** Ha combustivel, mas o ar esta fechado. */
    NO_AIR,
    BURNING,
    /** Queima com falta de ar: parte do combustivel vira fumaca. */
    SMOKING,
    /** A fonte nao e mais quente que o corpo e nao consegue aquece-lo (lava). */
    SOURCE_TOO_COLD,
    /** Protecao: o corpo atingiu a temperatura maxima; volta sozinha ao esfriar. */
    OVERHEAT_CUTOFF
}
