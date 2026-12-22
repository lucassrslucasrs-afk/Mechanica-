package com.mechanica.structures.assembly;

import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.StructureView;
import java.util.List;

/**
 * Edicao do mundo pela montagem. {@code B} e a copia completa de um bloco: estado mais todos os dados (inventario etc.),
 * independente do original. Todas as operacoes ocorrem na mesma thread e no mesmo tick.
 */
public interface StructureWorld<B> extends StructureView {
    /** Carregado e dentro dos limites do mundo. */
    boolean canEdit(GridPos pos);

    /** Vazio ou ocupado por algo substituivel (ar, agua, grama). */
    boolean isFree(GridPos pos);

    B capture(GridPos pos);

    /** Retira o bloco sem soltar itens, sem avisar vizinhos e esvaziando o original. */
    void clear(GridPos pos);

    /**
     * Coloca o bloco com seus dados, sem avisar vizinhos. Repetir sobre o mesmo bloco deve recompor os dados.
     *
     * @return falso se o mundo recusou
     */
    boolean place(GridPos pos, B block);

    /** Devolve o que havia numa posicao livre. */
    void restore(GridPos pos, B previous);

    /** O mundo tem este bloco (mesmo estado) na posicao. */
    boolean holds(GridPos pos, B block);

    B rotated(B block, QuarterTurn turn);

    /** Avisa vizinhos e luz, uma vez, depois de tudo no lugar. */
    void settle(List<GridPos> changed);
}
