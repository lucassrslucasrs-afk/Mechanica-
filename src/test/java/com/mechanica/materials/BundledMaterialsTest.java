package com.mechanica.materials;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Le os JSON de materiais EMBUTIDOS (sem biblioteca JSON) e valida propriedades e fontes. */
class BundledMaterialsTest {
    private static final List<String> NAMES = List.of("iron", "copper", "gold", "diamond", "coal", "wood", "stone", "redstone", "steel", "hardened_steel", "red_alloy");

    private static String read(String name) throws Exception {
        try (InputStream in = BundledMaterialsTest.class.getResourceAsStream("/data/mechanica/mechanica/material/" + name + ".json")) {
            assertNotNull(in, "JSON ausente: " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void allBundledMaterialsHaveCompleteValidProperties() throws Exception {
        for (String name : NAMES) {
            String json = read(name);
            Map<String, Double> props = new HashMap<>();
            for (MaterialProperty p : MaterialProperty.values()) {
                Matcher m = Pattern.compile("\"" + p.key() + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(json);
                assertTrue(m.find(), name + " sem " + p.key());
                props.put(p.key(), Double.parseDouble(m.group(1)));
            }
            assertTrue(MaterialProperty.validate(props).isEmpty(), name + ": " + MaterialProperty.validate(props));
            assertTrue(PhysicalProperties.fromMap(props).isPresent());
        }
    }

    @Test
    void sourcesAreWellFormedAndNotSharedBetweenMaterials() throws Exception {
        Map<String, String> owner = new HashMap<>();
        for (String name : NAMES) {
            Matcher arr = Pattern.compile("\"sources\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(read(name));
            assertTrue(arr.find());
            Matcher s = Pattern.compile("\"([^\"]+)\"").matcher(arr.group(1));
            int n = 0;
            while (s.find()) {
                n++;
                assertTrue(SourceRef.parse(s.group(1)).isPresent(), name + ": " + s.group(1));
                assertNull(owner.put(s.group(1), name), "fonte repetida: " + s.group(1));
            }
            assertTrue(n > 0, name + " sem fontes");
        }
    }

    @Test
    void sanityOrderingBetweenMaterials() throws Exception {
        // coerencias fisicas basicas dos valores de referencia (nao dependem de gameplay)
        double cu = value("copper", "electrical_conductivity"), fe = value("iron", "electrical_conductivity");
        assertTrue(cu > fe);
        assertTrue(value("diamond", "hardness") >= value("iron", "hardness"));
        assertTrue(value("copper", "thermal_conductivity") > value("iron", "thermal_conductivity"));
        assertTrue(value("gold", "density") > value("iron", "density"));
        assertTrue(value("wood", "electrical_conductivity") < 1e-6);
    }

    private static double value(String name, String key) throws Exception {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(read(name));
        assertTrue(m.find());
        return Double.parseDouble(m.group(1));
    }
}
