package com.mechanica.storage.supply;

import java.util.Comparator;
import java.util.List;

/** Ordem de atendimento: prioridade, depois quem esta mais vazio, depois o mais perto. Assim postos iguais dividem o que ha. */
public final class SupplyPlanner {
    public static final int HIGHEST = 1;
    public static final int NORMAL = 2;
    public static final int LOWEST = 3;

    private SupplyPlanner() {}

    /** So os que ainda precisam de algo. */
    public static <P, K> List<Need<P, K>> order(List<Need<P, K>> needs) {
        return needs.stream().filter(n -> n.missing() > 0L)
                .sorted(Comparator.<Need<P, K>>comparingInt(Need::priority).thenComparingDouble(Need::coverage).thenComparingInt(Need::distance))
                .toList();
    }

    /**
     * Quanto mandar agora.
     *
     * @param available estoque na origem
     * @param reserve minimo que deve ficar na origem
     * @param batch maximo por viagem
     */
    public static int amount(Need<?, ?> need, long available, long reserve, int batch) {
        return (int) Math.max(0L, Math.min(Math.min(need.missing(), available - reserve), batch));
    }
}
