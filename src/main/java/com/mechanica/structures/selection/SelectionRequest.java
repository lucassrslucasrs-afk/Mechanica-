package com.mechanica.structures.selection;

import java.util.Set;

/**
 * Pedido de selecao.
 *
 * @param seed bloco de onde a busca parte
 * @param excluded blocos que o jogador retirou da estrutura
 * @param bonds colas aplicadas
 * @param region a estrutura nao passa desta caixa; nula = sem limite alem dos gerais
 * @param required funcoes sem as quais a estrutura nao pode ser montada (ex.: um assento de comando)
 */
public record SelectionRequest(GridPos seed, SelectionMode mode, Set<GridPos> excluded, Set<Bond> bonds, GridBox region,
                               StructureLimits limits, Set<StructureRole> required) {
    public SelectionRequest {
        if (seed == null || mode == null || limits == null) {
            throw new IllegalArgumentException("seed, mode e limits obrigatorios");
        }
        excluded = Set.copyOf(excluded);
        bonds = Set.copyOf(bonds);
        required = Set.copyOf(required);
    }

    public static SelectionRequest of(GridPos seed, SelectionMode mode, StructureLimits limits) {
        return new SelectionRequest(seed, mode, Set.of(), Set.of(), null, limits, Set.of());
    }

    public SelectionRequest withBonds(Set<Bond> glue) {
        return new SelectionRequest(seed, mode, excluded, glue, region, limits, required);
    }

    boolean allows(GridPos p) {
        return !excluded.contains(p) && (region == null || region.contains(p));
    }
}
