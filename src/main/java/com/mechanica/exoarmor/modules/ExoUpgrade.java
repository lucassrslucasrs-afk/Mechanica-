package com.mechanica.exoarmor.modules;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.Locale;

/**
 * Componentes proprios de cada peca: tres por peca, um de cada, que trocam a versao basica da MK-I por uma melhor. O efeito de
 * cada um fica em {@link ExoLoadout}.
 */
public enum ExoUpgrade {
    VISOR(ExoPiece.HELMET, 2),
    SENSORS(ExoPiece.HELMET, 3),
    PROCESSOR(ExoPiece.HELMET, 3),
    CORE(ExoPiece.CHESTPLATE, 3),
    COMPARTMENT(ExoPiece.CHESTPLATE, 1),
    DISTRIBUTOR(ExoPiece.CHESTPLATE, 2),
    ACTUATORS(ExoPiece.ARMS, 2),
    TOOLS(ExoPiece.ARMS, 1),
    ARM_STABILIZERS(ExoPiece.ARMS, 1),
    PISTONS(ExoPiece.LEGGINGS, 2),
    DAMPERS(ExoPiece.LEGGINGS, 1),
    CONTROLLERS(ExoPiece.LEGGINGS, 2),
    SOLES(ExoPiece.BOOTS, 1),
    CONTACT_SENSORS(ExoPiece.BOOTS, 2),
    AUX_THRUSTERS(ExoPiece.BOOTS, 3);

    private final ExoPiece piece;
    private final int minGeneration;

    ExoUpgrade(ExoPiece piece, int minGeneration) {
        this.piece = piece;
        this.minGeneration = minGeneration;
    }

    /** Geracao minima: o que e so mecanico entra na MK-I; o eletrico pede MK-II; o eletronico fino, MK-III. */
    public com.mechanica.exoarmor.core.ExoGeneration minGeneration() {
        return com.mechanica.exoarmor.core.ExoGeneration.of(minGeneration);
    }

    public ExoPiece piece() {
        return piece;
    }

    public String id() {
        return "exo_part_" + name().toLowerCase(Locale.ROOT);
    }
}
