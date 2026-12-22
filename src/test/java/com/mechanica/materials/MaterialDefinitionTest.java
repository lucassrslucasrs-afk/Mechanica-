package com.mechanica.materials;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaterialDefinitionTest {
    private static MaterialDefinition def(List<String> src, Map<String, Double> props) {
        return new MaterialDefinition(MaterialCategory.METAL, "material.test", src, props);
    }

    @Test
    void validDefinitionHasNoErrors() {
        assertTrue(def(List.of("minecraft:iron_ingot", "#minecraft:logs"), Map.of("custom_factor", 7.8)).validate().isEmpty());
        assertTrue(def(null, null).validate().isEmpty());
    }

    @Test
    void detectsEachKindOfError() {
        assertEquals(1, def(List.of("bad source"), Map.of()).validate().size());
        assertEquals(1, def(List.of("a:b", "a:b"), Map.of()).validate().size());
        assertEquals(1, def(List.of(), Map.of("Bad-Key", 1.0)).validate().size());
        assertEquals(1, def(List.of(), Map.of("x", Double.NaN)).validate().size());
        assertEquals(1, def(List.of(), Map.of("x", Double.POSITIVE_INFINITY)).validate().size());
        assertFalse(new MaterialDefinition(null, "k", List.of(), Map.of()).validate().isEmpty());
        assertFalse(new MaterialDefinition(MaterialCategory.GEM, " ", List.of(), Map.of()).validate().isEmpty());
    }

    @Test
    void isImmutableCopy() {
        Map<String, Double> props = new HashMap<>(Map.of("a", 1.0));
        MaterialDefinition d = def(List.of(), props);
        props.put("b", 2.0);
        assertEquals(1, d.properties().size());
        assertThrows(UnsupportedOperationException.class, () -> d.properties().put("c", 3.0));
        assertThrows(UnsupportedOperationException.class, () -> d.sources().add("x:y"));
    }

    @Test
    void categoryIdsAreUniqueAndRoundTrip() {
        Set<String> ids = new HashSet<>();
        for (MaterialCategory c : MaterialCategory.values()) {
            assertTrue(ids.add(c.id()));
            assertEquals(c, MaterialCategory.byId(c.id()).orElseThrow());
        }
        assertTrue(MaterialCategory.byId("unknown").isEmpty());
    }
}
