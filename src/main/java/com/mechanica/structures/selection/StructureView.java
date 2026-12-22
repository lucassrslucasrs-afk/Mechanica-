package com.mechanica.structures.selection;

/** Leitura do mundo usada pela selecao. Nao pode carregar chunks. */
public interface StructureView {
    boolean isLoaded(GridPos pos);

    /** So chamado para posicoes carregadas. */
    BlockTraits traits(GridPos pos);
}
