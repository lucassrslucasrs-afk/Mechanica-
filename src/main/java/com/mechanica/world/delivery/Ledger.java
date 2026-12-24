package com.mechanica.world.delivery;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Pedidos de um jogador: os aceitos, quanto ja foi entregue e o nivel, que faz os proximos crescerem. */
public final class Ledger {
    public static final int MAX_ACTIVE = 3;
    /** Pedidos que nao voltam a ser oferecidos. */
    private static final int REMEMBERED = 64;
    private static final int FIRST_LEVEL = 2;

    /** @param delivered caixotes ou blocos ja entregues */
    public record Entry(Contract contract, int delivered) {
        public int left() {
            return contract.crates() - delivered;
        }
    }

    /** O que uma entrega fez. */
    public enum Result { UNKNOWN, PARTIAL, DONE, LEVEL_UP }

    private final Map<UUID, Entry> active = new LinkedHashMap<>();
    private final Set<UUID> closed = new LinkedHashSet<>();
    private int completed;

    public Ledger() {}

    /** Do disco. */
    public Ledger(List<Entry> entries, List<UUID> closed, int completed) {
        if (completed < 0) {
            throw new IllegalArgumentException("Entregas negativas: " + completed);
        }
        entries.stream().filter(e -> e.delivered() >= 0 && e.left() > 0).limit(MAX_ACTIVE).forEach(e -> active.put(e.contract().id(), e));
        this.closed.addAll(closed);
        this.completed = completed;
    }

    public List<Entry> active() {
        return new ArrayList<>(active.values());
    }

    public List<UUID> closed() {
        return new ArrayList<>(closed);
    }

    /** Pedidos completos. */
    public int completed() {
        return completed;
    }

    /** Pedidos completos para chegar a um nivel: 2, 5, 9, 14... cada um pede um pouco mais que o anterior. */
    static int needed(int level) {
        return level * (level + 2 * FIRST_LEVEL - 1) / 2;
    }

    public int level() {
        int level = 0;
        while (needed(level + 1) <= completed) {
            level++;
        }
        return level;
    }

    /** Quantos pedidos faltam para o proximo nivel. */
    public int toNextLevel() {
        return needed(level() + 1) - completed;
    }

    public Entry find(UUID id) {
        return active.get(id);
    }

    /** Verdadeiro se este pedido ja foi aceito ou encerrado. */
    public boolean knows(UUID id) {
        return active.containsKey(id) || closed.contains(id);
    }

    /** @return falso se ja o conhece ou se ha pedidos demais */
    public boolean accept(Contract contract) {
        if (knows(contract.id()) || active.size() >= MAX_ACTIVE) {
            return false;
        }
        active.put(contract.id(), new Entry(contract, 0));
        return true;
    }

    /** Desiste: o pedido some e nao volta. */
    public boolean abandon(UUID id) {
        return active.remove(id) != null && close(id);
    }

    private boolean close(UUID id) {
        closed.add(id);
        for (Iterator<UUID> old = closed.iterator(); closed.size() > REMEMBERED; ) {
            old.next();
            old.remove();
        }
        return true;
    }

    /** Um caixote ou bloco chegou. */
    public Result deliver(UUID id) {
        Entry e = active.get(id);
        if (e == null) {
            return Result.UNKNOWN;
        }
        if (e.left() > 1) {
            active.put(id, new Entry(e.contract(), e.delivered() + 1));
            return Result.PARTIAL;
        }
        active.remove(id);
        close(id);
        int before = level();
        completed++;
        return level() > before ? Result.LEVEL_UP : Result.DONE;
    }
}
