package com.mechanica.world.delivery;

import java.nio.charset.StandardCharsets;
import java.util.SplittableRandom;
import java.util.UUID;

/** Inventa pedidos. A mesma semente da sempre o mesmo pedido: nao adianta fechar e abrir o quadro. */
public final class ContractMaker {
    private static final int MAX_CRATES = 12;
    private static final int MAX_LODES = 24;
    /** Niveis ate o caixote passar para o proximo tamanho. */
    private static final int LEVELS_PER_SIZE = 3;

    private ContractMaker() {}

    /** Quantos caixotes: um no comeco, e cada vez mais. */
    private static int crates(int level, SplittableRandom random) {
        return Math.min(MAX_CRATES, 1 + level / 2 + random.nextInt(1 + level / 3));
    }

    private static UUID id(String origin, long seed) {
        return UUID.nameUUIDFromBytes((origin + ":" + seed).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Carga para uma vila.
     *
     * @param origin quem pede: o quadro ou o aldeao
     * @param profession do aldeao, ou nulo
     */
    public static Contract village(String origin, long seed, int level, String profession, String dimension, int x, int z) {
        SplittableRandom random = new SplittableRandom(id(origin, seed).getMostSignificantBits());
        Goods.Good good = Goods.pick(level, profession, random);
        LoadSize size = LoadSize.values()[Math.min(LoadSize.values().length - 1, level / LEVELS_PER_SIZE)];
        return new Contract(id(origin, seed), Contract.Kind.VILLAGE, good.item(), good.count(), crates(level, random), size, dimension, x, z);
    }

    /** Minerio de uma jazida para o proprio quadro. */
    public static Contract lode(String origin, long seed, int level, LodeKind kind, String dimension, int x, int z) {
        SplittableRandom random = new SplittableRandom(id(origin, seed).getMostSignificantBits());
        return new Contract(id(origin, seed), Contract.Kind.LODE, "mechanica:" + kind.id(), 1, Math.min(MAX_LODES, 2 * crates(level, random)), LoadSize.SMALL, dimension, x, z);
    }
}
