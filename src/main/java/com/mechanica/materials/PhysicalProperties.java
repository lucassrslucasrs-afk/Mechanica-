package com.mechanica.materials;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Conjunto completo e validado das propriedades fisicas de um material. Unidades: ver {@link MaterialProperty}.
 */
public record PhysicalProperties(
        double density,
        double hardness,
        double tensileStrength,
        double thermalConductivity,
        double electricalConductivity,
        double specificHeat,
        double maxOperatingTemperature,
        double wearResistance) {

    public PhysicalProperties {
        check(MaterialProperty.DENSITY, density);
        check(MaterialProperty.HARDNESS, hardness);
        check(MaterialProperty.TENSILE_STRENGTH, tensileStrength);
        check(MaterialProperty.THERMAL_CONDUCTIVITY, thermalConductivity);
        check(MaterialProperty.ELECTRICAL_CONDUCTIVITY, electricalConductivity);
        check(MaterialProperty.SPECIFIC_HEAT, specificHeat);
        check(MaterialProperty.MAX_OPERATING_TEMPERATURE, maxOperatingTemperature);
        check(MaterialProperty.WEAR_RESISTANCE, wearResistance);
    }

    private static void check(MaterialProperty p, double v) {
        if (!p.accepts(v)) {
            throw new IllegalArgumentException(p.key() + "=" + v + " fora de [" + p.min() + ", " + p.max() + "] " + p.unit());
        }
    }

    /**
     * Le o conjunto de um mapa de propriedades. Retorna vazio se nenhuma propriedade fisica estiver
     * presente; lanca {@link IllegalArgumentException} se o conjunto for parcial ou invalido.
     */
    public static Optional<PhysicalProperties> fromMap(Map<String, Double> m) {
        List<String> errors = MaterialProperty.validate(m);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
        if (!m.containsKey(MaterialProperty.DENSITY.key())) {
            return Optional.empty();
        }
        return Optional.of(new PhysicalProperties(
                m.get("density"), m.get("hardness"), m.get("tensile_strength"),
                m.get("thermal_conductivity"), m.get("electrical_conductivity"),
                m.get("specific_heat"), m.get("max_operating_temperature"), m.get("wear_resistance")));
    }

    /** Difusividade termica alpha = k / (rho * c), em m²/s. Derivada, usada no modelo termico (Etapa 05). */
    public double thermalDiffusivity() {
        return thermalConductivity / (density * specificHeat);
    }

    /** Capacidade termica volumetrica rho * c, em J/(m³·K). */
    public double volumetricHeatCapacity() {
        return density * specificHeat;
    }
}
