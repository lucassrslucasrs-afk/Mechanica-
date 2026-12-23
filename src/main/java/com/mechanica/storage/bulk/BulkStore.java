package com.mechanica.storage.bulk;

import java.util.function.BiPredicate;

/**
 * Muito de uma coisa so. Vazio, aceita qualquer tipo, a menos que esteja travado no ultimo.
 *
 * @param <K> tipo guardado
 */
public final class BulkStore<K> {
    private final BiPredicate<K, K> same;
    /** Nulo se livre. */
    private K type;
    private long count;
    private boolean locked;

    public BulkStore(BiPredicate<K, K> same) {
        this.same = same;
    }

    public K type() {
        return type;
    }

    public long count() {
        return count;
    }

    public boolean isLocked() {
        return locked;
    }

    /** Travado, continua reservado para o tipo mesmo vazio. Sem tipo nao ha o que travar. */
    public void setLocked(boolean value) {
        locked = value && type != null;
        release();
    }

    public boolean accepts(K k) {
        return type == null || same.test(type, k);
    }

    /** Quanto cabe do tipo; 0 se for outro, ou se a capacidade diminuiu depois de cheio. */
    public long room(K k, long capacity) {
        return accepts(k) ? Math.max(0L, capacity - count) : 0L;
    }

    /** Retorna quanto entrou. */
    public long insert(K k, long amount, long capacity) {
        long in = Math.min(requirePositive(amount), room(k, capacity));
        if (in > 0L) {
            if (type == null) {
                type = k;
            }
            count += in;
        }
        return in;
    }

    /** Retorna quanto saiu. */
    public long extract(long amount) {
        long out = Math.min(requirePositive(amount), count);
        count -= out;
        release();
        return out;
    }

    public void restore(K k, long amount, boolean lock) {
        if (amount < 0L || k == null && (amount > 0L || lock)) {
            throw new IllegalArgumentException("Conteudo invalido: " + k + " x " + amount);
        }
        type = k;
        count = amount;
        locked = lock;
        release();
    }

    private void release() {
        if (count == 0L && !locked) {
            type = null;
        }
    }

    private static long requirePositive(long amount) {
        if (amount < 0L) {
            throw new IllegalArgumentException("Quantidade negativa: " + amount);
        }
        return amount;
    }
}
