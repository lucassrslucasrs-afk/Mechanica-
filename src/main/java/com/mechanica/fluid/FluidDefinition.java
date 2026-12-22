package com.mechanica.fluid;

import com.mechanica.materials.SourceRef;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Fluido carregado de datapack (registry "mechanica:fluid"). Um fluido novo so precisa de um JSON.
 *
 * @param fluids fluidos do jogo (ou tags) representados; vazio se nao existe como bloco, como o ar
 * @param density kg/m³; 0 em gases
 * @param molarMass kg/mol; 0 em liquidos
 */
public record FluidDefinition(String phase, String translationKey, List<String> fluids, double density, double molarMass,
                              double viscosity, double specificHeat, double minTemperature, double maxTemperature) {
    public FluidDefinition {
        fluids = fluids == null ? List.of() : List.copyOf(fluids);
    }

    /** Lista de erros; vazia se a definicao e valida. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (translationKey == null || translationKey.isBlank()) {
            errors.add("translation_key ausente");
        }
        Set<String> seen = new HashSet<>();
        for (String f : fluids) {
            if (SourceRef.parse(f).isEmpty()) {
                errors.add("fluido invalido: '" + f + "'");
            } else if (!seen.add(f)) {
                errors.add("fluido duplicado: '" + f + "'");
            }
        }
        if (FluidPhase.byId(phase).isEmpty()) {
            errors.add("fase desconhecida: '" + phase + "'");
        } else {
            try {
                properties();
            } catch (IllegalArgumentException e) {
                errors.add(e.getMessage());
            }
        }
        return errors;
    }

    /** Propriedades fisicas; exige definicao valida. */
    public FluidProperties properties() {
        return new FluidProperties(FluidPhase.byId(phase).orElseThrow(), density, molarMass, viscosity, specificHeat,
                minTemperature, maxTemperature);
    }
}
