package com.mechanica.structures.selection;

/** Se e como um bloco entra numa estrutura movel. */
public enum Mobility {
    /** Ar, fluido ou bloco substituivel: nunca faz parte. */
    EMPTY,
    MOVABLE,
    /** Terreno natural: so entra se for colado de proposito. */
    TERRAIN,
    /** Mancal ou base que fica no mundo enquanto a estrutura se move. */
    JOINT,
    /** Nunca se move; se estiver colado, impede a montagem. */
    IMMOVABLE
}
