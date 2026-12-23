package com.mechanica.world.village;

/**
 * Uma troca com um aldeao, sempre com esmeraldas de um dos lados.
 *
 * @param profession profissao do jogo, como {@code toolsmith}
 * @param level nivel do aldeao, 1 a 5
 * @param side quem paga em esmeraldas
 * @param item o que troca de maos
 * @param uses quantas vezes por reposicao de estoque
 */
public record VillageOffer(String profession, int level, Side side, String item, int count, int emeralds, int uses) {
    public static final int MAX_LEVEL = 5;
    private static final int STACK = 64;

    public enum Side {
        /** O aldeao compra do jogador. */
        BUYS,
        /** O aldeao vende ao jogador. */
        SELLS
    }

    public VillageOffer {
        if (level < 1 || level > MAX_LEVEL || count < 1 || count > STACK || emeralds < 1 || emeralds > STACK || uses < 1) {
            throw new IllegalArgumentException("troca invalida: " + profession + " " + item);
        }
    }

    /** Experiencia que a troca da ao aldeao: cresce com o nivel, como nas trocas do jogo. */
    public int experience() {
        return side == Side.BUYS ? 10 * level : 5 * level;
    }
}
