package com.mechanica.physics.collision;

import com.mechanica.structures.selection.GridPos;

/** Leitura das formas do mundo. Nao pode carregar chunks. */
public interface TerrainView {
    boolean isLoaded(GridPos pos);

    /** So chamado para posicoes carregadas. */
    CellShape shape(GridPos pos);

    /** Verdadeiro so com a certeza de que nao ha nada solido na caixa, limites inclusive. Uma resposta rapida; na duvida, falso. */
    default boolean isOpen(GridPos min, GridPos max) {
        return false;
    }
}
