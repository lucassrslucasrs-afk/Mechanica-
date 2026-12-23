package com.mechanica.industrial.modular;

import java.util.Map;

/** Tipos de maquina modular: o que cada uma exige e aceita. O que nao esta na lista e incompativel. */
public enum ModularBlueprint {
    ENGINE(Map.of(ModuleKind.CASING, 2, ModuleKind.BURNER, 1, ModuleKind.TURBINE, 1, ModuleKind.BEARING, 1, ModuleKind.COOLING, 0)),
    PROCESSOR(Map.of(ModuleKind.CASING, 2, ModuleKind.DRIVE, 1, ModuleKind.BEARING, 1, ModuleKind.COOLING, 0));

    private final Map<ModuleKind, Integer> minimum;

    ModularBlueprint(Map<ModuleKind, Integer> minimum) {
        this.minimum = minimum;
    }

    /** Quantidade minima de cada modulo aceito. */
    public Map<ModuleKind, Integer> minimum() {
        return minimum;
    }

    public boolean accepts(ModuleKind kind) {
        return minimum.containsKey(kind);
    }
}
