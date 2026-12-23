package com.mechanica.storage.supply;

/**
 * O que falta num posto.
 *
 * @param <P> posto
 * @param <K> item
 * @param priority 1 = atendido primeiro
 * @param desired estoque que o posto quer manter
 * @param present ja esta la
 * @param moving a caminho
 * @param distance tamanho da rota, em blocos
 */
public record Need<P, K>(P post, K item, int priority, int desired, long present, long moving, int distance) {
    public Need {
        if (desired < 1 || present < 0L || moving < 0L) {
            throw new IllegalArgumentException("Pedido invalido: " + desired + ", " + present + ", " + moving);
        }
    }

    /** Quanto ainda mandar; 0 se o que ha e o que vem ja bastam. */
    public long missing() {
        return Math.max(0L, desired - present - moving);
    }

    /** Parte do estoque garantida, contando o que esta a caminho. */
    double coverage() {
        return (double) (present + moving) / desired;
    }
}
