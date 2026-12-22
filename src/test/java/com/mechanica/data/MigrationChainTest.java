package com.mechanica.data;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.migration.MigrationChain;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MigrationChainTest {
    private static MigrationChain<Map<String, Object>> chain() {
        return MigrationChain.<Map<String, Object>>builder(3)
                .add(1, m -> { Map<String, Object> r = new HashMap<>(m); r.put("energyJ", ((Integer) m.get("energy")) * 1000.0); r.remove("energy"); return r; })
                .add(2, m -> { Map<String, Object> r = new HashMap<>(m); r.put("tempK", 293.15); return r; })
                .build();
    }

    @Test
    void migratesAcrossAllSteps() throws Exception {
        Map<String, Object> old = new HashMap<>(Map.of("energy", 5));
        Map<String, Object> out = chain().migrate(old, 1);
        assertEquals(5000.0, out.get("energyJ"));
        assertEquals(293.15, out.get("tempK"));
        assertFalse(out.containsKey("energy"));
        assertEquals(1, old.size()); // original intacto
    }

    @Test
    void migratesFromMiddleVersionAndCurrentIsNoop() throws Exception {
        Map<String, Object> v2 = new HashMap<>(Map.of("energyJ", 1.0));
        assertEquals(293.15, chain().migrate(v2, 2).get("tempK"));
        Map<String, Object> v3 = new HashMap<>(Map.of("x", 1));
        assertEquals(v3, chain().migrate(v3, 3));
    }

    @Test
    void rejectsInvalidVersions() {
        assertThrows(DataCorruptionException.class, () -> chain().migrate(new HashMap<>(), 0));
        assertThrows(DataCorruptionException.class, () -> chain().migrate(new HashMap<>(), 4));
    }

    @Test
    void failingStepBecomesCorruption() {
        // v1 espera a chave "energy": sem ela o passo falha (NullPointerException) e vira DataCorruptionException
        assertThrows(DataCorruptionException.class, () -> chain().migrate(new HashMap<>(), 1));
    }

    @Test
    void incompleteOrDuplicateChainFailsAtBuild() {
        assertThrows(IllegalStateException.class, () -> MigrationChain.<String>builder(3).add(1, s -> s).build());
        assertThrows(IllegalArgumentException.class, () -> MigrationChain.<String>builder(3).add(1, s -> s).add(1, s -> s));
        assertThrows(IllegalArgumentException.class, () -> MigrationChain.<String>builder(2).add(2, s -> s));
        assertEquals(1, MigrationChain.<String>builder(1).build().currentVersion());
    }
}
