package com.mechanica.structures.selection;

import com.mechanica.api.network.Face;

/**
 * O que a selecao precisa saber de um bloco.
 *
 * @param massKg massa (> 0 em blocos que podem se mover)
 * @param support face em que se apoia (tocha, alavanca, porta), ou nulo se se sustenta sozinho
 * @param partner lado da outra metade (porta, cama, bau duplo, pistao estendido), ou nulo
 * @param waterlogged contem agua, que nao vai junto
 * @param stateToken identifica o estado do bloco, para perceber mudancas entre a previa e a montagem
 */
public record BlockTraits(Mobility mobility, StructureRole role, double massKg, Face support, Face partner,
                          boolean waterlogged, long stateToken) {
    public static final BlockTraits AIR = new BlockTraits(Mobility.EMPTY, StructureRole.ORDINARY, 0, null, null, false, 0);

    public BlockTraits {
        if (mobility == null || role == null) {
            throw new IllegalArgumentException("mobility e role obrigatorios");
        }
        boolean canMove = mobility == Mobility.MOVABLE || mobility == Mobility.TERRAIN;
        if (!Double.isFinite(massKg) || (canMove ? massKg <= 0.0 : massKg < 0.0)) {
            throw new IllegalArgumentException("Massa invalida para " + mobility + ": " + massKg);
        }
    }

    public static BlockTraits ordinary(double massKg, long stateToken) {
        return new BlockTraits(Mobility.MOVABLE, StructureRole.ORDINARY, massKg, null, null, false, stateToken);
    }

    public BlockTraits withRole(StructureRole r) {
        return new BlockTraits(mobility, r, massKg, support, partner, waterlogged, stateToken);
    }

    public BlockTraits withMobility(Mobility m) {
        return new BlockTraits(m, role, massKg, support, partner, waterlogged, stateToken);
    }

    public BlockTraits withSupport(Face f) {
        return new BlockTraits(mobility, role, massKg, f, partner, waterlogged, stateToken);
    }

    public BlockTraits withPartner(Face f) {
        return new BlockTraits(mobility, role, massKg, support, f, waterlogged, stateToken);
    }
}
