package com.mechanica.core.system;

import java.util.List;

/** Resultado imutavel de {@link SystemRegistry#initialize(Environment)}. */
public record InitReport(List<Entry> entries) {

    public enum Status {
        INITIALIZED,
        SKIPPED_NOT_APPLICABLE,
        SKIPPED_DEPENDENCY_FAILED,
        FAILED
    }

    public record Entry(String systemId, Status status, String detail) {}

    public InitReport {
        entries = List.copyOf(entries);
    }

    public boolean hasFailures() {
        return entries.stream().anyMatch(e ->
                e.status() == Status.FAILED || e.status() == Status.SKIPPED_DEPENDENCY_FAILED);
    }

    public long count(Status status) {
        return entries.stream().filter(e -> e.status() == status).count();
    }
}
