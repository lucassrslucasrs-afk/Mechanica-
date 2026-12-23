package com.mechanica.industrial.production;

import com.mechanica.api.machine.MachineState;
import com.mechanica.industrial.machine.MachineIssue;

/** O que uma maquina esta fazendo, do ponto de vista da producao. */
public enum Activity {
    WORKING,
    /** Falta material, combustivel, agua ou ferramenta. */
    STARVED,
    /** Saida cheia. */
    BLOCKED,
    /** Falta rotacao ou potencia. */
    UNPOWERED,
    /** Desligada por alguem. */
    OFF,
    /** So volta com a intervencao de alguem, ou depois de esfriar. */
    BROKEN;

    /** @param issue motivo da parada; nulo se funciona */
    public static Activity of(MachineState state, MachineIssue issue) {
        if (issue == null) {
            return switch (state) {
                case OPERATING, OVERLOADED -> WORKING;
                case OFF -> OFF;
                case IDLE -> STARVED;
                case BLOCKED -> BLOCKED;
                case OVERHEATED, DAMAGED -> BROKEN;
            };
        }
        return switch (issue.kind()) {
            case SWITCHED_OFF -> OFF;
            case NO_INPUT, NO_FUEL, NO_WATER, NO_TOOL -> STARVED;
            case OUTPUT_FULL -> BLOCKED;
            case LOW_POWER, CONDITION_LOW -> UNPOWERED;
            case WORN_OUT, TOO_HOT, MISSING_COMPONENT, CONDITION_HIGH, TOOL_TOO_SOFT, TOO_IMPRECISE, BAD_STRUCTURE, TOO_MUCH_MATERIAL, TOO_HARD,
                 JAMMED -> BROKEN;
        };
    }
}
