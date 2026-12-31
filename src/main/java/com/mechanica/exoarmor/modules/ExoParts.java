package com.mechanica.exoarmor.modules;

import com.mechanica.exoarmor.core.ExoPiece;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** O que esta instalado numa peca: modulos (na ordem em que entraram) e componentes. */
public record ExoParts(List<ExoModule> modules, Set<ExoUpgrade> upgrades) {
    public static final ExoParts EMPTY = new ExoParts(List.of(), Set.of());

    public ExoParts {
        modules = List.copyOf(modules);
        upgrades = upgrades.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(upgrades));
    }

    /** Por que um modulo nao entra; nulo se entra. */
    public enum Problem { WRONG_PIECE, GENERATION, FULL, LIMIT, HAS_IT }

    public Problem check(ExoPiece piece, ExoModule module) {
        return check(piece, null, module);
    }

    /** @param gen geracao da peca; nulo nao confere geracao (e usa os espacos da MK-I) */
    public Problem check(ExoPiece piece, com.mechanica.exoarmor.core.ExoGeneration gen, ExoModule module) {
        if (!module.pieces().contains(piece)) {
            return Problem.WRONG_PIECE;
        }
        if (gen != null && gen.ordinal() < module.minGeneration().ordinal()) {
            return Problem.GENERATION;
        }
        if (modules.size() >= (gen == null ? piece.moduleSlots() : gen.slots(piece))) {
            return Problem.FULL;
        }
        return count(module) >= module.maxPerPiece() ? Problem.LIMIT : null;
    }

    public Problem check(ExoPiece piece, ExoUpgrade upgrade) {
        return check(piece, null, upgrade);
    }

    public Problem check(ExoPiece piece, com.mechanica.exoarmor.core.ExoGeneration gen, ExoUpgrade upgrade) {
        if (upgrade.piece() != piece) {
            return Problem.WRONG_PIECE;
        }
        if (gen != null && gen.ordinal() < upgrade.minGeneration().ordinal()) {
            return Problem.GENERATION;
        }
        return upgrades.contains(upgrade) ? Problem.HAS_IT : null;
    }

    public int count(ExoModule module) {
        return (int) modules.stream().filter(m -> m == module).count();
    }

    public boolean has(ExoUpgrade upgrade) {
        return upgrades.contains(upgrade);
    }

    public ExoParts with(ExoModule module) {
        List<ExoModule> m = new ArrayList<>(modules);
        m.add(module);
        return new ExoParts(m, upgrades);
    }

    public ExoParts with(ExoUpgrade upgrade) {
        Set<ExoUpgrade> u = upgrades.isEmpty() ? EnumSet.noneOf(ExoUpgrade.class) : EnumSet.copyOf(upgrades);
        u.add(upgrade);
        return new ExoParts(modules, u);
    }

    /** Tira o ultimo modulo; sem modulos, um componente (o ultimo na ordem). Devolve o que saiu, ou nulo. */
    public Removal removeLast() {
        if (!modules.isEmpty()) {
            List<ExoModule> m = new ArrayList<>(modules);
            ExoModule out = m.remove(m.size() - 1);
            return new Removal(new ExoParts(m, upgrades), out, null);
        }
        if (!upgrades.isEmpty()) {
            EnumSet<ExoUpgrade> u = EnumSet.copyOf(upgrades);
            ExoUpgrade out = new java.util.TreeSet<>(u).last();
            u.remove(out);
            return new Removal(new ExoParts(modules, u), null, out);
        }
        return null;
    }

    /** Tira um modulo escolhido (pela posicao na lista), ou nulo se nao existe. */
    public Removal removeModule(int index) {
        if (index < 0 || index >= modules.size()) {
            return null;
        }
        List<ExoModule> m = new ArrayList<>(modules);
        ExoModule out = m.remove(index);
        return new Removal(new ExoParts(m, upgrades), out, null);
    }

    /** Tira um componente, ou nulo se nao esta instalado. */
    public Removal removeUpgrade(ExoUpgrade upgrade) {
        if (!upgrades.contains(upgrade)) {
            return null;
        }
        EnumSet<ExoUpgrade> u = EnumSet.copyOf(upgrades);
        u.remove(upgrade);
        return new Removal(new ExoParts(modules, u), null, upgrade);
    }

    public record Removal(ExoParts parts, ExoModule module, ExoUpgrade upgrade) {}

    public double massKg() {
        return modules.stream().mapToDouble(ExoModule::massKg).sum();
    }

    public boolean isEmpty() {
        return modules.isEmpty() && upgrades.isEmpty();
    }
}
