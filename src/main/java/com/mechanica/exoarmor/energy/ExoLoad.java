package com.mechanica.exoarmor.energy;

import com.mechanica.exoarmor.core.ExoPiece;

/**
 * O que gasta energia eletrica na armadura e de que peca depende. As potencias sao de eletronica embarcada de verdade, para
 * dar ordem de grandeza: um computador de placa unica gasta 5 a 15 W, uma microtela de visor 1 a 6 W, uma camera termica ou
 * de visao noturna 5 a 10 W, um sensor de distancia a laser 8 a 12 W.
 */
public enum ExoLoad {
    /** Unidade de processamento no peitoral: sem ela nada eletronico funciona. */
    PROCESSOR(ExoPiece.CHESTPLATE, 12.0, true),
    /** Visor do capacete: mostra o estado da armadura. */
    HUD(ExoPiece.HELMET, 6.0, true),
    /** Sensores de temperatura e de falhas (capacete e peitoral). */
    THERMAL(ExoPiece.HELMET, 3.0, true),
    /** Identificacao do que esta na mira: nome, vida e distancia. */
    ENTITY_ID(ExoPiece.HELMET, 10.0, false),
    /** Camera de visao noturna, so quando ligada. */
    NIGHT_VISION(ExoPiece.HELMET, 8.0, false);

    private final ExoPiece piece;
    private final double watts;
    private final boolean essential;

    ExoLoad(ExoPiece piece, double watts, boolean essential) {
        this.piece = piece;
        this.watts = watts;
        this.essential = essential;
    }

    public ExoPiece piece() {
        return piece;
    }

    public double watts() {
        return watts;
    }

    /** Essencial: fica ligado mesmo abaixo da reserva do perfil. */
    public boolean essential() {
        return essential;
    }

    public int bit() {
        return 1 << ordinal();
    }
}
