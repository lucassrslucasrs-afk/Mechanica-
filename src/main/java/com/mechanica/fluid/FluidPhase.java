package com.mechanica.fluid;

import java.util.Optional;

/** Fase do fluido. O id textual e o usado nos datapacks. */
public enum FluidPhase {
    /** Densidade constante. */
    LIQUID("liquid"),
    /** Gas ideal: a densidade depende da pressao e da temperatura. */
    GAS("gas");

    private final String id;

    FluidPhase(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<FluidPhase> byId(String id) {
        for (FluidPhase p : values()) {
            if (p.id.equals(id)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }
}
