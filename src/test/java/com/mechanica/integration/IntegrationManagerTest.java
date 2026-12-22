package com.mechanica.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IntegrationManagerTest {
    record Integ(String modId, boolean fails, List<String> log) implements OptionalIntegration {
        public void initialize() throws Exception {
            if (fails) throw new Exception("boom");
            log.add(modId);
        }
    }

    @Test
    void initializesOnlyPresentModsAndIsolatesFailures() {
        List<String> log = new ArrayList<>();
        IntegrationManager m = new IntegrationManager();
        m.register(new Integ("a", false, log));
        m.register(new Integ("b", true, log));
        m.register(new Integ("c", false, log));
        List<IntegrationManager.Result> r = m.initializeAll(Set.of("a", "b")::contains);
        assertEquals(List.of("a"), log);
        assertEquals(IntegrationManager.Status.INITIALIZED, r.get(0).status());
        assertEquals(IntegrationManager.Status.FAILED, r.get(1).status());
        assertEquals(IntegrationManager.Status.SKIPPED_MOD_ABSENT, r.get(2).status());
    }

    @Test
    void rejectsDuplicatesAndLateOperations() {
        IntegrationManager m = new IntegrationManager();
        m.register(new Integ("a", false, new ArrayList<>()));
        assertThrows(IllegalArgumentException.class, () -> m.register(new Integ("a", false, new ArrayList<>())));
        m.initializeAll(id -> false);
        assertThrows(IllegalStateException.class, () -> m.initializeAll(id -> false));
        assertThrows(IllegalStateException.class, () -> m.register(new Integ("z", false, new ArrayList<>())));
    }
}
