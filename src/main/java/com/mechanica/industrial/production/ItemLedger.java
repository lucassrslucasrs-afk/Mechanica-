package com.mechanica.industrial.production;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Quanto de cada item foi gasto e feito: total e ritmo recente.
 *
 * @param <K> item
 */
public final class ItemLedger<K> {
    /** Itens acompanhados, no maximo: os primeiros que aparecerem. */
    public static final int MAX_ITEMS = 64;
    private static final double SECONDS_PER_MINUTE = 60.0;

    /** @param consumed total gasto; {@code produced} total feito */
    public record Totals(long consumed, long produced) {
        public Totals {
            if (consumed < 0L || produced < 0L) {
                throw new IllegalArgumentException("Totais negativos: " + consumed + ", " + produced);
            }
        }
    }

    private static final class Entry {
        private long consumed;
        private long produced;
        private final long[] recentConsumed;
        private final long[] recentProduced;

        private Entry(int buckets) {
            recentConsumed = new long[buckets];
            recentProduced = new long[buckets];
        }
    }

    private final int buckets;
    private final double bucketSeconds;
    private final Map<K, Entry> entries = new LinkedHashMap<>();
    private int current;
    /** Periodos completos ja vistos, ate {@code buckets - 1}. */
    private int complete;

    /**
     * @param buckets periodos na janela do ritmo, contando o que esta em andamento
     * @param bucketSeconds duracao de cada um
     */
    public ItemLedger(int buckets, double bucketSeconds) {
        if (buckets < 2 || !(bucketSeconds > 0.0)) {
            throw new IllegalArgumentException("Janela invalida: " + buckets + " x " + bucketSeconds);
        }
        this.buckets = buckets;
        this.bucketSeconds = bucketSeconds;
    }

    private Entry entry(K item) {
        Entry e = entries.get(item);
        if (e == null && entries.size() < MAX_ITEMS) {
            e = new Entry(buckets);
            entries.put(item, e);
        }
        return e;
    }

    public void consumed(K item, long amount) {
        Entry e = entry(item);
        if (e != null) {
            e.consumed += amount;
            e.recentConsumed[current] += amount;
        }
    }

    public void produced(K item, long amount) {
        Entry e = entry(item);
        if (e != null) {
            e.produced += amount;
            e.recentProduced[current] += amount;
        }
    }

    /** Fecha o periodo atual e comeca outro. */
    public void nextPeriod() {
        current = (current + 1) % buckets;
        complete = Math.min(complete + 1, buckets - 1);
        for (Entry e : entries.values()) {
            e.recentConsumed[current] = 0L;
            e.recentProduced[current] = 0L;
        }
    }

    public Set<K> items() {
        return Set.copyOf(entries.keySet());
    }

    public Totals totals(K item) {
        Entry e = entries.get(item);
        return e == null ? new Totals(0L, 0L) : new Totals(e.consumed, e.produced);
    }

    public void restore(K item, Totals t) {
        Entry e = entry(item);
        if (e != null) {
            e.consumed = t.consumed();
            e.produced = t.produced();
        }
    }

    public void clear() {
        entries.clear();
        complete = 0;
    }

    public double consumedPerMinute(K item) {
        Entry e = entries.get(item);
        return e == null ? 0.0 : perMinute(e.recentConsumed);
    }

    public double producedPerMinute(K item) {
        Entry e = entries.get(item);
        return e == null ? 0.0 : perMinute(e.recentProduced);
    }

    /** So periodos completos: o atual ainda esta pela metade. */
    private double perMinute(long[] recent) {
        if (complete == 0) {
            return 0.0;
        }
        long sum = 0L;
        for (int i = 1; i <= complete; i++) {
            sum += recent[Math.floorMod(current - i, buckets)];
        }
        return sum * SECONDS_PER_MINUTE / (complete * bucketSeconds);
    }

    /** Minutos ate o estoque acabar no ritmo atual; infinito se nao esta diminuindo. */
    public double minutesLeft(K item, long stock) {
        double net = consumedPerMinute(item) - producedPerMinute(item);
        return net > 0.0 ? stock / net : Double.POSITIVE_INFINITY;
    }
}
