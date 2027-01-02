package com.mechanica.backpack;

/**
 * Onde fica cada espaco da mochila: 0 a 44 os comuns, 45 a 49 os compartimentos laterais (na ordem de {@link Compartment}),
 * 50 a 54 as melhorias. E tambem quanto pesa o que esta dentro.
 */
public final class BackpackLayout {
    private BackpackLayout() {}

    public static final int MAIN = 45;
    public static final int SIDES = 5;
    public static final int UPGRADES = 5;
    public static final int SIZE = MAIN + SIDES + UPGRADES;
    public static final int FIRST_SIDE = MAIN;
    public static final int FIRST_UPGRADE = MAIN + SIDES;
    /** Baias de expansao shulker (so na MK-V) e espacos de cada modulo: 27 pilhas de 64 = 1728 itens. */
    public static final int BAYS = 10;
    public static final int MODULE_SLOTS = 27;
    public static final int MODULE_ITEMS = MODULE_SLOTS * 64;
    /** Dentro do modulo a dobra dimensional deixa o conteudo com 10% do peso; o modulo vazio pesa 4 kg. */
    public static final double MODULE_WEIGHT_SHARE = 0.10;
    public static final double MODULE_KG = 4.0;
    /** Geracao que tem as baias. */
    public static final int BAY_GENERATION = 5;

    /** Uma pilha cheia pesa isto nas costas (kg); pilhas pela metade pesam a metade. */
    public static final double KG_PER_FULL_STACK = 0.5;

    /** Os cinco compartimentos laterais: cada um so aceita o que a sua regra deixa. */
    public enum Compartment {
        /** Combustivel: o que queima numa fornalha e os galoes do mod (a propulsao a vapor e a combustao vao tirar daqui). */
        FUEL,
        /** Agua: baldes e reservatorios (para a caldeira da propulsao a vapor). */
        WATER,
        /** Energia: baterias e celulas (para o sistema eletrico). */
        ENERGY,
        /** Ferramentas: o que tem durabilidade e nao empilha. */
        TOOLS,
        /** Pecas de reposicao: engrenagens, rolamentos, borracha, cola, valvulas (para a manutencao). */
        SPARES;

        public int slot() {
            return FIRST_SIDE + ordinal();
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public enum Kind { MAIN, SIDE, UPGRADE }

    public static Kind kind(int slot) {
        if (slot < 0 || slot >= SIZE) {
            throw new IllegalArgumentException("espaco " + slot);
        }
        return slot < FIRST_SIDE ? Kind.MAIN : slot < FIRST_UPGRADE ? Kind.SIDE : Kind.UPGRADE;
    }

    /** O compartimento de um espaco lateral, ou nulo. */
    public static Compartment compartment(int slot) {
        return kind(slot) == Kind.SIDE ? Compartment.values()[slot - FIRST_SIDE] : null;
    }

    /** O espaco de melhoria {@code slot} esta liberado nesta geracao. */
    public static boolean unlocked(int slot, BackpackGeneration gen) {
        return kind(slot) != Kind.UPGRADE || slot - FIRST_UPGRADE < gen.upgradeSlots();
    }

    /** Peso do conteudo: cada pilha pela fracao de cheia. {@code counts[i]} e {@code max[i]} por espaco. */
    public static double contentKg(int[] counts, int[] max) {
        double kg = 0.0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0 && max[i] > 0) {
                kg += KG_PER_FULL_STACK * Math.min(1.0, counts[i] / (double) max[i]);
            }
        }
        return kg;
    }
}
