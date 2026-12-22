package com.mechanica.physics.collision;

import com.mechanica.structures.selection.GridPos;

/** Leitura das formas do mundo. Nao pode carregar chunks. */
public interface TerrainView {
    boolean isLoaded(GridPos pos);

    /** So chamado para posicoes carregadas. */
    CellShape shape(GridPos pos);
}
