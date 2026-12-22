package com.mechanica.structures.assembly;

import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.Set;

/**
 * @param positions em {@link Status#PLACED} e {@link Status#PARTIAL}, blocos que ficaram no mundo; em
 *                  {@link Status#BLOCKED}, posicoes ocupadas ou fora de alcance
 * @param bonds colas entre blocos colocados, ja nas posicoes do mundo
 * @param failure descricao tecnica do erro, para o log; nula se nao houve
 */
public record DisassemblyResult(Status status, List<GridPos> positions, Set<Bond> bonds, String failure) {
    public enum Status {
        PLACED,
        /** Nao cabe ali; nada foi alterado. */
        BLOCKED,
        /** Erro no meio; tudo voltou para a estrutura. */
        ROLLED_BACK,
        /** Erro no meio e alguns blocos ficaram no mundo; a estrutura continua com os demais. */
        PARTIAL
    }

    public DisassemblyResult {
        positions = List.copyOf(positions);
        bonds = Set.copyOf(bonds);
    }
}
