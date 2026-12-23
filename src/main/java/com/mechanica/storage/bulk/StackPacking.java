package com.mechanica.storage.bulk;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/** Junta pilhas incompletas. O resultado nunca tem mais pilhas que a entrada, entao sempre cabe de volta. */
public final class StackPacking {
    private StackPacking() {}

    /** @param limit maximo da pilha */
    public record Lot<K>(K key, int count, int limit) {
        public Lot {
            if (count < 1 || limit < 1) {
                throw new IllegalArgumentException("Pilha invalida: " + count + " de " + limit);
            }
        }
    }

    /** Agrupa os iguais na ordem em que o primeiro aparece. */
    public static <K> List<Lot<K>> pack(List<Lot<K>> lots, BiPredicate<K, K> same) {
        List<Lot<K>> kinds = new ArrayList<>();
        List<Long> totals = new ArrayList<>();
        for (Lot<K> lot : lots) {
            int i = 0;
            while (i < kinds.size() && !same.test(kinds.get(i).key(), lot.key())) {
                i++;
            }
            if (i == kinds.size()) {
                kinds.add(lot);
                totals.add(0L);
            }
            totals.set(i, totals.get(i) + lot.count());
        }
        List<Lot<K>> out = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            Lot<K> kind = kinds.get(i);
            // uma pilha acima do limite (de outro mod) continua do tamanho que era
            int limit = Math.max(kind.limit(), kind.count());
            for (long left = totals.get(i); left > 0L; left -= limit) {
                out.add(new Lot<>(kind.key(), (int) Math.min(left, limit), kind.limit()));
            }
        }
        return out;
    }
}
