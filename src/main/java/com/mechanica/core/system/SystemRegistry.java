package com.mechanica.core.system;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registro central de sistemas do Mechanica (Modulo 01).
 *
 * <p>Responsabilidades: ordenar sistemas por dependencia, inicializa-los de forma isolada
 * (uma falha desabilita o sistema e seus dependentes, sem derrubar os demais) e produzir um relatorio.
 * Erros de programacao (id duplicado, dependencia inexistente, ciclo) falham alto e cedo.
 *
 * <p>Nao e thread-safe: uso previsto na thread principal de carregamento.
 */
public final class SystemRegistry {
    private final Map<String, MechanicaSystem> systems = new LinkedHashMap<>();
    private boolean initialized;

    public void register(MechanicaSystem system) {
        if (initialized) {
            throw new IllegalStateException("Registro de sistemas ja inicializado: " + system.id());
        }
        if (systems.putIfAbsent(system.id(), system) != null) {
            throw new IllegalArgumentException("Sistema duplicado: " + system.id());
        }
    }

    public int size() {
        return systems.size();
    }

    public InitReport initialize(Environment environment) {
        if (initialized) {
            throw new IllegalStateException("Sistemas ja inicializados");
        }
        initialized = true;

        List<MechanicaSystem> order = resolveOrder();
        List<InitReport.Entry> entries = new ArrayList<>();
        Set<String> ok = new HashSet<>();
        Set<String> notApplicable = new HashSet<>();

        for (MechanicaSystem system : order) {
            String id = system.id();
            if (!system.appliesTo(environment)) {
                notApplicable.add(id);
                entries.add(new InitReport.Entry(id, InitReport.Status.SKIPPED_NOT_APPLICABLE, environment.name()));
                continue;
            }
            String blocker = null;
            for (String dep : system.dependencies()) {
                if (!ok.contains(dep) && !notApplicable.contains(dep)) {
                    blocker = dep;
                    break;
                }
            }
            if (blocker != null) {
                entries.add(new InitReport.Entry(id, InitReport.Status.SKIPPED_DEPENDENCY_FAILED, blocker));
                continue;
            }
            try {
                system.initialize();
                ok.add(id);
                entries.add(new InitReport.Entry(id, InitReport.Status.INITIALIZED, ""));
            } catch (Exception | LinkageError e) {
                entries.add(new InitReport.Entry(id, InitReport.Status.FAILED, e.toString()));
            }
        }
        return new InitReport(entries);
    }

    /** Ordenacao topologica estavel (ordem de registro como desempate). */
    private List<MechanicaSystem> resolveOrder() {
        Map<String, Integer> state = new HashMap<>(); // 1 = visitando, 2 = concluido
        List<MechanicaSystem> result = new ArrayList<>();
        for (MechanicaSystem s : systems.values()) {
            visit(s, state, result, new ArrayList<>());
        }
        return result;
    }

    private void visit(MechanicaSystem s, Map<String, Integer> state, List<MechanicaSystem> out, List<String> path) {
        Integer st = state.get(s.id());
        if (st != null && st == 2) {
            return;
        }
        path.add(s.id());
        if (st != null && st == 1) {
            throw new IllegalStateException("Dependencia circular entre sistemas: " + String.join(" -> ", path));
        }
        state.put(s.id(), 1);
        for (String depId : s.dependencies()) {
            MechanicaSystem dep = systems.get(depId);
            if (dep == null) {
                throw new IllegalStateException("Sistema '" + s.id() + "' depende de '" + depId + "', que nao esta registrado");
            }
            visit(dep, state, out, path);
        }
        state.put(s.id(), 2);
        path.remove(path.size() - 1);
        out.add(s);
    }
}
