package com.mechanica.materials;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Propriedades fisicas padronizadas dos materiais (Modulo 07), com UNIDADE e FAIXA valida.
 *
 * <p>Escalas: propriedades em unidades do SI representam valores reais de referencia (ordem de grandeza
 * de manuais, a serem revistos). {@link #HARDNESS} (Mohs equivalente) e {@link #WEAR_RESISTANCE}
 * (indice 0..1) sao escalas de GAMEPLAY, nao SI. {@link #MAX_OPERATING_TEMPERATURE} e um limite
 * operacional de jogabilidade, NAO o ponto de fusao. Materiais ficticios (ex.: redstone) usam valores de
 * gameplay. Ver docs/propriedades-materiais.md.
 */
public enum MaterialProperty {
    DENSITY("density", "kg/m³", 1.0, 30000.0, false, "Densidade"),
    HARDNESS("hardness", "Mohs (equivalente)", 0.0, 10.0, true, "Dureza"),
    TENSILE_STRENGTH("tensile_strength", "MPa", 0.0, 20000.0, false, "Resistencia mecanica (tracao)"),
    THERMAL_CONDUCTIVITY("thermal_conductivity", "W/(m·K)", 0.0, 5000.0, false, "Condutividade termica"),
    ELECTRICAL_CONDUCTIVITY("electrical_conductivity", "S/m", 0.0, 1.0e8, false, "Condutividade eletrica"),
    SPECIFIC_HEAT("specific_heat", "J/(kg·K)", 50.0, 20000.0, false, "Capacidade termica especifica"),
    MAX_OPERATING_TEMPERATURE("max_operating_temperature", "K", 200.0, 5000.0, true, "Temperatura maxima operacional"),
    WEAR_RESISTANCE("wear_resistance", "indice 0..1", 0.0, 1.0, true, "Resistencia ao desgaste");

    private final String key;
    private final String unit;
    private final double min;
    private final double max;
    private final boolean gameplayScale;
    private final String description;

    MaterialProperty(String key, String unit, double min, double max, boolean gameplayScale, String description) {
        this.key = key;
        this.unit = unit;
        this.min = min;
        this.max = max;
        this.gameplayScale = gameplayScale;
        this.description = description;
    }

    public String key() {
        return key;
    }

    public String unit() {
        return unit;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    /** Verdadeiro se a escala/valor e uma aproximacao de gameplay e nao uma grandeza SI de referencia. */
    public boolean isGameplayScale() {
        return gameplayScale;
    }

    public String description() {
        return description;
    }

    public boolean accepts(double value) {
        return Double.isFinite(value) && value >= min && value <= max;
    }

    public static Optional<MaterialProperty> byKey(String key) {
        for (MaterialProperty p : values()) {
            if (p.key.equals(key)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    /**
     * Valida as propriedades fisicas conhecidas de um mapa: faixas validas e, se alguma estiver presente,
     * TODAS devem estar (conjunto consistente). Chaves desconhecidas sao ignoradas aqui.
     */
    public static List<String> validate(Map<String, Double> properties) {
        List<String> errors = new ArrayList<>();
        List<MaterialProperty> missing = new ArrayList<>();
        boolean any = false;
        for (MaterialProperty p : values()) {
            Double v = properties.get(p.key);
            if (v == null) {
                missing.add(p);
                continue;
            }
            any = true;
            if (!p.accepts(v)) {
                errors.add(p.key + "=" + v + " fora de [" + p.min + ", " + p.max + "] " + p.unit);
            }
        }
        if (any && !missing.isEmpty()) {
            StringBuilder sb = new StringBuilder("propriedades fisicas incompletas, faltam:");
            missing.forEach(m -> sb.append(' ').append(m.key));
            errors.add(sb.toString());
        }
        return errors;
    }
}
