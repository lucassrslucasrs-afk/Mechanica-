package com.mechanica.data.migration;

import com.mechanica.data.DataCorruptionException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Cadeia de migracao de esquema para dados do tipo {@code T} (na pratica, CompoundTag; generica para
 * ser testavel sem Minecraft). Cada passo {@code v} migra de {@code v} para {@code v+1}. A cadeia
 * exige passos contiguos de 1 ate {@code current-1}: lacunas sao erro de programacao e falham ao construir.
 */
public final class MigrationChain<T> {
    private final int currentVersion;
    private final Map<Integer, UnaryOperator<T>> steps;

    private MigrationChain(int currentVersion, Map<Integer, UnaryOperator<T>> steps) {
        this.currentVersion = currentVersion;
        this.steps = steps;
    }

    public static <T> Builder<T> builder(int currentVersion) {
        return new Builder<>(currentVersion);
    }

    public int currentVersion() {
        return currentVersion;
    }

    /**
     * Migra {@code data} da versao armazenada ate a atual. O chamador deve passar uma COPIA se quiser
     * preservar o original em caso de falha.
     */
    public T migrate(T data, int storedVersion) throws DataCorruptionException {
        if (storedVersion < 1 || storedVersion > currentVersion) {
            throw new DataCorruptionException("Versao fora do intervalo migravel: " + storedVersion
                    + " (atual " + currentVersion + ")");
        }
        T result = data;
        for (int v = storedVersion; v < currentVersion; v++) {
            try {
                result = steps.get(v).apply(result);
            } catch (RuntimeException e) {
                throw new DataCorruptionException("Falha na migracao v" + v + " -> v" + (v + 1), e);
            }
            if (result == null) {
                throw new DataCorruptionException("Migracao v" + v + " -> v" + (v + 1) + " retornou nulo");
            }
        }
        return result;
    }

    public static final class Builder<T> {
        private final int currentVersion;
        private final Map<Integer, UnaryOperator<T>> steps = new HashMap<>();

        private Builder(int currentVersion) {
            if (currentVersion < 1) {
                throw new IllegalArgumentException("Versao atual deve ser >= 1");
            }
            this.currentVersion = currentVersion;
        }

        /** Registra o passo que migra de {@code fromVersion} para {@code fromVersion + 1}. */
        public Builder<T> add(int fromVersion, UnaryOperator<T> step) {
            if (fromVersion < 1 || fromVersion >= currentVersion) {
                throw new IllegalArgumentException("Passo fora do intervalo [1, " + (currentVersion - 1) + "]: " + fromVersion);
            }
            if (steps.putIfAbsent(fromVersion, step) != null) {
                throw new IllegalArgumentException("Passo de migracao duplicado: " + fromVersion);
            }
            return this;
        }

        public MigrationChain<T> build() {
            for (int v = 1; v < currentVersion; v++) {
                if (!steps.containsKey(v)) {
                    throw new IllegalStateException("Cadeia de migracao incompleta: falta v" + v + " -> v" + (v + 1));
                }
            }
            return new MigrationChain<>(currentVersion, Map.copyOf(steps));
        }
    }
}
