package com.mechanica.industrial.machine;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import java.util.Locale;

/**
 * Por que a maquina nao esta trabalhando, para mostrar ao jogador.
 *
 * @param state estado padronizado correspondente
 * @param quantity grandeza fora da faixa, ou nulo se nao e o caso
 */
public record MachineIssue(Kind kind, MachineState state, Quantity quantity) {
    public enum Kind {
        SWITCHED_OFF,
        WORN_OUT,
        TOO_HOT,
        MISSING_COMPONENT,
        CONDITION_LOW,
        CONDITION_HIGH,
        NO_INPUT,
        NO_FUEL,
        NO_WATER,
        NO_TOOL,
        TOOL_TOO_SOFT,
        TOO_IMPRECISE,
        BAD_STRUCTURE,
        OUTPUT_FULL,
        LOW_POWER,
        TOO_MUCH_MATERIAL,
        TOO_HARD,
        JAMMED;

        public String translationKey() {
            return "machine.mechanica.issue." + name().toLowerCase(Locale.ROOT);
        }
    }

    public static MachineIssue of(Kind kind) {
        MachineState state = switch (kind) {
            case SWITCHED_OFF -> MachineState.OFF;
            case WORN_OUT -> MachineState.DAMAGED;
            case TOO_HOT -> MachineState.OVERHEATED;
            case NO_INPUT, NO_FUEL, NO_WATER, NO_TOOL, LOW_POWER -> MachineState.IDLE;
            case MISSING_COMPONENT, OUTPUT_FULL, JAMMED, TOO_IMPRECISE, BAD_STRUCTURE -> MachineState.BLOCKED;
            case TOO_MUCH_MATERIAL, TOO_HARD, TOOL_TOO_SOFT -> MachineState.OVERLOADED;
            case CONDITION_LOW, CONDITION_HIGH -> throw new IllegalArgumentException("Usar condition(...)");
        };
        return new MachineIssue(kind, state, null);
    }

    static MachineIssue condition(OperatingCondition c, boolean low) {
        return new MachineIssue(low ? Kind.CONDITION_LOW : Kind.CONDITION_HIGH, low ? c.below() : c.above(), c.quantity());
    }
}
