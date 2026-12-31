package com.mechanica.exoarmor.crafting;

import com.mechanica.exoarmor.core.ExoGeneration;
import java.util.List;

/**
 * Manutencao na estacao: chapas novas devolvem 25% da estrutura, a calibracao devolve 25% dos mecanismos. O material e o
 * da geracao da peca (uma MK-IV e consertada com zenithium), e a energia cresce com ela.
 */
public enum ExoService {
    REPAIR, CALIBRATE;

    public static final double AMOUNT = 0.25;

    public ExoBlueprint.Stage stage(ExoGeneration g) {
        return switch (this) {
            case REPAIR -> new ExoBlueprint.Stage("repair", switch (g) {
                case MK1 -> List.of(new ExoBlueprint.Ingredient("mechanica:steel_plate", 2));
                case MK2 -> List.of(new ExoBlueprint.Ingredient("mechanica:steel_plate", 2), new ExoBlueprint.Ingredient("mechanica:copper_plate", 1));
                case MK3 -> List.of(new ExoBlueprint.Ingredient("mechanica:veridium_plate", 1));
                case MK4 -> List.of(new ExoBlueprint.Ingredient("mechanica:zenithium_plate", 1));
            }, 20_000.0 * g.structure());
            case CALIBRATE -> new ExoBlueprint.Stage("calibration", g.ordinal() < 2
                    ? List.of(new ExoBlueprint.Ingredient("mechanica:bearing", 1), new ExoBlueprint.Ingredient("mechanica:steel_gear", 1))
                    : List.of(new ExoBlueprint.Ingredient("mechanica:bearing", 1), new ExoBlueprint.Ingredient("mechanica:precision_gear", 1)), 15_000.0 * g.torque());
        };
    }
}
