package com.mechanica.materials;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaterialPropertyTest {
    static Map<String, Double> iron() {
        Map<String, Double> m = new HashMap<>();
        m.put("density", 7870.0);
        m.put("hardness", 4.0);
        m.put("tensile_strength", 350.0);
        m.put("thermal_conductivity", 80.0);
        m.put("electrical_conductivity", 1.0e7);
        m.put("specific_heat", 449.0);
        m.put("max_operating_temperature", 800.0);
        m.put("wear_resistance", 0.5);
        return m;
    }

    @Test
    void keysUniqueAndRangesSane() {
        Set<String> keys = new HashSet<>();
        for (MaterialProperty p : MaterialProperty.values()) {
            assertTrue(keys.add(p.key()));
            assertTrue(p.min() < p.max());
            assertFalse(p.unit().isBlank());
            assertEquals(p, MaterialProperty.byKey(p.key()).orElseThrow());
        }
        assertTrue(MaterialProperty.byKey("nope").isEmpty());
        assertTrue(MaterialProperty.DENSITY.min() > 0.0); // evita divisao por zero na difusividade
        assertTrue(MaterialProperty.SPECIFIC_HEAT.min() > 0.0);
    }

    @Test
    void completeSetParses() {
        PhysicalProperties p = PhysicalProperties.fromMap(iron()).orElseThrow();
        assertEquals(7870.0, p.density());
        // alpha = 80 / (7870 * 449) = 2.264e-5 m²/s
        assertTrue(Math.abs(p.thermalDiffusivity() - 2.264e-5) / 2.264e-5 < 0.01);
        assertEquals(7870.0 * 449.0, p.volumetricHeatCapacity());
    }

    @Test
    void noPhysicalKeysMeansEmpty() {
        assertTrue(PhysicalProperties.fromMap(Map.of("custom", 1.0)).isEmpty());
        assertTrue(PhysicalProperties.fromMap(Map.of()).isEmpty());
    }

    @Test
    void partialOrOutOfRangeSetsAreRejected() {
        Map<String, Double> partial = iron();
        partial.remove("hardness");
        assertThrows(IllegalArgumentException.class, () -> PhysicalProperties.fromMap(partial));
        assertFalse(MaterialProperty.validate(partial).isEmpty());

        Map<String, Double> bad = iron();
        bad.put("density", 0.0);
        assertThrows(IllegalArgumentException.class, () -> PhysicalProperties.fromMap(bad));
        bad.put("density", 7870.0);
        bad.put("wear_resistance", 1.5);
        assertEquals(1, MaterialProperty.validate(bad).size());
        bad.put("wear_resistance", Double.NaN);
        assertEquals(1, MaterialProperty.validate(bad).size());
        assertThrows(IllegalArgumentException.class, () -> new PhysicalProperties(1, 1, 1, 1, 1, 0.0, 300, 0.5));
    }

    @Test
    void definitionUsesPhysicalValidation() {
        MaterialDefinition ok = new MaterialDefinition(MaterialCategory.METAL, "k", java.util.List.of(), iron());
        assertTrue(ok.validate().isEmpty());
        assertTrue(ok.physical().isPresent());
        Map<String, Double> partial = iron();
        partial.remove("specific_heat");
        assertFalse(new MaterialDefinition(MaterialCategory.METAL, "k", java.util.List.of(), partial).validate().isEmpty());
    }
}
