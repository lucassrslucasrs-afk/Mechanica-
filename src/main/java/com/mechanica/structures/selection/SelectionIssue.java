package com.mechanica.structures.selection;

/**
 * Problema encontrado na selecao.
 *
 * @param pos primeiro bloco envolvido; nulo se nao se aplica
 * @param count quantos blocos tem o mesmo problema
 */
public record SelectionIssue(Kind kind, GridPos pos, int count) {
    public enum Kind {
        // ---- impedem a montagem ----
        /** O bloco inicial e ar, foi excluido ou nao pode se mover. */
        INVALID_SEED(true),
        TOO_MANY_BLOCKS(true),
        TOO_HEAVY(true),
        TOO_LARGE(true),
        /** A estrutura continua num chunk descarregado. */
        UNLOADED(true),
        /** Colada (ou presa a outra metade) em um bloco que nunca se move. */
        HELD_BY_IMMOVABLE(true),
        /** So uma metade de porta, cama ou bau duplo entraria. */
        SPLIT_BLOCK(true),
        /** Falta uma funcao exigida. */
        MISSING_ROLE(true),
        // ---- avisos ----
        /** Blocos vizinhos que encostam na estrutura e vao ficar para tras. */
        LEAVES_NEIGHBORS(false),
        /** Tochas, alavancas e afins cujo apoio nao vai junto: vao cair. */
        LOSES_SUPPORT(false),
        /** A agua dentro do bloco nao vai junto. */
        LOSES_WATER(false);

        private final boolean blocking;

        Kind(boolean blocking) {
            this.blocking = blocking;
        }

        public boolean blocking() {
            return blocking;
        }

        /** Chave de traducao da mensagem. */
        public String translationKey() {
            return "structure.mechanica.issue." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
