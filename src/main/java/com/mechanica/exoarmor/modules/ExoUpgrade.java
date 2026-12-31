package com.mechanica.exoarmor.modules;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.Locale;

/**
 * Componentes proprios de cada peca: tres por peca, um de cada, que trocam a versao basica da MK-I por uma melhor. O efeito de
 * cada um fica em {@link ExoLoadout}.
 */
public enum ExoUpgrade {
    VISOR(ExoPiece.HELMET),
    SENSORS(ExoPiece.HELMET),
    PROCESSOR(ExoPiece.HELMET),
    CORE(ExoPiece.CHESTPLATE),
    COMPARTMENT(ExoPiece.CHESTPLATE),
    DISTRIBUTOR(ExoPiece.CHESTPLATE),
    ACTUATORS(ExoPiece.ARMS),
    TOOLS(ExoPiece.ARMS),
    ARM_STABILIZERS(ExoPiece.ARMS),
    PISTONS(ExoPiece.LEGGINGS),
    DAMPERS(ExoPiece.LEGGINGS),
    CONTROLLERS(ExoPiece.LEGGINGS),
    SOLES(ExoPiece.BOOTS),
    CONTACT_SENSORS(ExoPiece.BOOTS),
    AUX_THRUSTERS(ExoPiece.BOOTS);

    private final ExoPiece piece;

    ExoUpgrade(ExoPiece piece) {
        this.piece = piece;
    }

    public ExoPiece piece() {
        return piece;
    }

    public String id() {
        return "exo_part_" + name().toLowerCase(Locale.ROOT);
    }
}
