package com.mechanica.integration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Registra e inicializa integracoes opcionais, isolando falhas. Logica pura (testavel). */
public final class IntegrationManager {
    public enum Status {
        INITIALIZED,
        SKIPPED_MOD_ABSENT,
        FAILED
    }

    public record Result(String modId, Status status, String detail) {}

    private final Map<String, OptionalIntegration> integrations = new LinkedHashMap<>();
    private boolean initialized;

    public void register(OptionalIntegration integration) {
        if (initialized) {
            throw new IllegalStateException("Integracoes ja inicializadas: " + integration.modId());
        }
        if (integrations.putIfAbsent(integration.modId(), integration) != null) {
            throw new IllegalArgumentException("Integracao duplicada para o mod: " + integration.modId());
        }
    }

    public int size() {
        return integrations.size();
    }

    public List<Result> initializeAll(Predicate<String> isModLoaded) {
        if (initialized) {
            throw new IllegalStateException("Integracoes ja inicializadas");
        }
        initialized = true;
        List<Result> results = new ArrayList<>();
        for (OptionalIntegration integration : integrations.values()) {
            String id = integration.modId();
            if (!isModLoaded.test(id)) {
                results.add(new Result(id, Status.SKIPPED_MOD_ABSENT, ""));
                continue;
            }
            try {
                integration.initialize();
                results.add(new Result(id, Status.INITIALIZED, ""));
            } catch (Exception | LinkageError e) {
                results.add(new Result(id, Status.FAILED, e.toString()));
            }
        }
        return results;
    }
}
