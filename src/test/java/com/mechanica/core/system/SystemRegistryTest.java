package com.mechanica.core.system;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SystemRegistryTest {
    record Sys(String id, Set<String> dependencies, boolean fails, List<String> log, Environment only)
            implements MechanicaSystem {
        Sys(String id, Set<String> deps, List<String> log) { this(id, deps, false, log, null); }
        public boolean appliesTo(Environment e) { return only == null || only == e; }
        public void initialize() throws Exception {
            if (fails) throw new Exception("boom");
            log.add(id);
        }
    }

    @Test
    void initializesInDependencyOrder() {
        List<String> log = new ArrayList<>();
        SystemRegistry r = new SystemRegistry();
        r.register(new Sys("b", Set.of("a"), log));
        r.register(new Sys("a", Set.of(), log));
        InitReport rep = r.initialize(Environment.DEDICATED_SERVER);
        assertEquals(List.of("a", "b"), log);
        assertFalse(rep.hasFailures());
    }

    @Test
    void failureDisablesDependentsOnly() {
        List<String> log = new ArrayList<>();
        SystemRegistry r = new SystemRegistry();
        r.register(new Sys("a", Set.of(), true, log, null));
        r.register(new Sys("b", Set.of("a"), log));
        r.register(new Sys("c", Set.of(), log));
        InitReport rep = r.initialize(Environment.CLIENT);
        assertEquals(List.of("c"), log);
        assertTrue(rep.hasFailures());
        assertEquals(1, rep.count(InitReport.Status.FAILED));
        assertEquals(1, rep.count(InitReport.Status.SKIPPED_DEPENDENCY_FAILED));
    }

    @Test
    void duplicateIdRejected() {
        SystemRegistry r = new SystemRegistry();
        r.register(new Sys("a", Set.of(), new ArrayList<>()));
        assertThrows(IllegalArgumentException.class, () -> r.register(new Sys("a", Set.of(), new ArrayList<>())));
    }

    @Test
    void cycleAndMissingDependencyFailLoudly() {
        SystemRegistry c = new SystemRegistry();
        c.register(new Sys("a", Set.of("b"), new ArrayList<>()));
        c.register(new Sys("b", Set.of("a"), new ArrayList<>()));
        assertThrows(IllegalStateException.class, () -> c.initialize(Environment.CLIENT));

        SystemRegistry m = new SystemRegistry();
        m.register(new Sys("a", Set.of("x"), new ArrayList<>()));
        assertThrows(IllegalStateException.class, () -> m.initialize(Environment.CLIENT));
    }

    @Test
    void environmentFilteringAndSingleInitialization() {
        List<String> log = new ArrayList<>();
        SystemRegistry r = new SystemRegistry();
        r.register(new Sys("clientOnly", Set.of(), false, log, Environment.CLIENT));
        InitReport rep = r.initialize(Environment.DEDICATED_SERVER);
        assertTrue(log.isEmpty());
        assertEquals(1, rep.count(InitReport.Status.SKIPPED_NOT_APPLICABLE));
        assertThrows(IllegalStateException.class, () -> r.initialize(Environment.CLIENT));
        assertThrows(IllegalStateException.class, () -> r.register(new Sys("late", Set.of(), log)));
    }
}
