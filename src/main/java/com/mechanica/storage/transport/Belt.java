package com.mechanica.storage.transport;

import java.util.ArrayList;
import java.util.List;

/**
 * Trecho de um bloco percorrido por pacotes, da entrada (0) a saida (1). Os pacotes mantem distancia e nunca se
 * ultrapassam; quem nao consegue sair espera na ponta e segura os de tras.
 *
 * @param <T> conteudo de um pacote
 */
public final class Belt<T> {
    public static final int CAPACITY = 4;
    /** Distancia minima entre pacotes. */
    public static final double SPACING = 1.0 / CAPACITY;

    /** Um pacote no trecho. */
    public static final class Parcel<T> {
        private T item;
        private double position;
        private double before;
        private long movedTick;

        private Parcel(T item, double position, long tick) {
            this.item = item;
            this.position = position;
            this.before = position;
            this.movedTick = tick;
        }

        public T item() {
            return item;
        }

        public double position() {
            return position;
        }

        /** Posicao entre o tick anterior e o atual, para desenhar. */
        public double position(double partialTick) {
            return before + (position - before) * partialTick;
        }
    }

    /** Para onde vai um pacote que chegou ao fim. */
    @FunctionalInterface
    public interface Exit<T> {
        /**
         * @param overflow quanto ele passou da ponta
         * @return o que nao coube, ou nulo se coube tudo
         */
        T offer(T item, double overflow);
    }

    /** Do mais adiantado ao mais atrasado. */
    private final List<Parcel<T>> parcels = new ArrayList<>(CAPACITY);

    public List<Parcel<T>> parcels() {
        return List.copyOf(parcels);
    }

    public boolean isEmpty() {
        return parcels.isEmpty();
    }

    public void clear() {
        parcels.clear();
    }

    public boolean hasRoom(double position) {
        if (parcels.size() >= CAPACITY) {
            return false;
        }
        for (Parcel<T> p : parcels) {
            if (Math.abs(p.position - position) < SPACING) {
                return false;
            }
        }
        return true;
    }

    /**
     * Poe um pacote; falso se nao ha lugar.
     *
     * @param overflow avanco que ele trazia do trecho anterior; usado se couber
     * @param tick tick atual: quem acabou de chegar so anda no proximo, qualquer que seja a ordem dos blocos
     */
    public boolean enter(T item, double entry, double overflow, long tick) {
        if (!hasRoom(entry)) {
            return false;
        }
        double advanced = Math.min(1.0, entry + Math.min(overflow, SPACING));
        insert(new Parcel<>(item, hasRoom(advanced) ? advanced : entry, tick));
        return true;
    }

    /** Repoe um pacote salvo, sem conferir a distancia. */
    public void restore(T item, double position) {
        if (!(position >= 0.0 && position <= 1.0) || parcels.size() >= CAPACITY) {
            throw new IllegalArgumentException("Pacote invalido em " + position);
        }
        insert(new Parcel<>(item, position, Long.MIN_VALUE));
    }

    private void insert(Parcel<T> parcel) {
        int i = 0;
        while (i < parcels.size() && parcels.get(i).position >= parcel.position) {
            i++;
        }
        parcels.add(i, parcel);
    }

    /**
     * Tira um pacote, ou parte dele.
     *
     * @param rest o que continua na esteira; nulo = nada
     */
    public void withdraw(Parcel<T> parcel, T rest) {
        if (rest == null) {
            parcels.remove(parcel);
        } else {
            parcel.item = rest;
        }
    }

    /** Move tudo; retorna verdadeiro se algum pacote saiu, inteiro ou em parte. */
    public boolean advance(double distance, long tick, Exit<T> exit) {
        boolean left = false;
        double limit = 1.0;
        for (int i = 0; i < parcels.size(); i++) {
            Parcel<T> p = parcels.get(i);
            p.before = p.position;
            if (p.movedTick != tick && distance > 0.0) {
                p.movedTick = tick;
                double wanted = p.position + distance;
                p.position = Math.max(p.position, Math.min(wanted, limit));
                if (p.position >= 1.0) {
                    T rest = exit.offer(p.item, wanted - 1.0);
                    if (rest == null) {
                        parcels.remove(i--);
                        left = true;
                        continue; // o de tras agora pode ir ate a ponta
                    }
                    left |= rest != p.item;
                    p.item = rest;
                }
            }
            limit = p.position - SPACING;
        }
        return left;
    }
}
