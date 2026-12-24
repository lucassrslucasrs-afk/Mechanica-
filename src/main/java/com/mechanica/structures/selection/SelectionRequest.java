package com.mechanica.structures.selection;

import java.util.Set;

/**
 * Pedido de selecao.
 *
 * @param seed bloco de onde a busca parte
 * @param excluded blocos que o jogador retirou da estrutura
 * @param bonds colas aplicadas
 * @param links blocos que vao juntos sem cola, como eixos encaixados; nao viajam com a estrutura
 * @param region a estrutura nao passa desta caixa; nula = sem limite alem dos gerais
 * @param required funcoes sem as quais a estrutura nao pode ser montada (ex.: um assento de comando)
 * @param along blocos que vao mesmo sem encostar no resto, como uma polia na outra ponta da correia
 */
public record SelectionRequest(GridPos seed, SelectionMode mode, Set<GridPos> excluded, Set<Bond> bonds, GridBox region,
                               StructureLimits limits, Set<StructureRole> required, Set<Bond> links, Set<GridPos> along) {
    public SelectionRequest {
        if (seed == null || mode == null || limits == null) {
            throw new IllegalArgumentException("seed, mode e limits obrigatorios");
        }
        excluded = Set.copyOf(excluded);
        bonds = Set.copyOf(bonds);
        required = Set.copyOf(required);
        links = Set.copyOf(links);
        along = Set.copyOf(along);
    }

    public SelectionRequest(GridPos seed, SelectionMode mode, Set<GridPos> excluded, Set<Bond> bonds, GridBox region, StructureLimits limits,
                            Set<StructureRole> required) {
        this(seed, mode, excluded, bonds, region, limits, required, Set.of(), Set.of());
    }

    public static SelectionRequest of(GridPos seed, SelectionMode mode, StructureLimits limits) {
        return new SelectionRequest(seed, mode, Set.of(), Set.of(), null, limits, Set.of());
    }

    /** O mesmo pedido, deixando so este bloco de fora. */
    public SelectionRequest without(GridPos left) {
        return new SelectionRequest(seed, mode, Set.of(left), bonds, region, limits, required, links, along);
    }

    public SelectionRequest withBonds(Set<Bond> glue) {
        return new SelectionRequest(seed, mode, excluded, glue, region, limits, required, links, along);
    }

    public SelectionRequest withLinks(Set<Bond> joined) {
        return new SelectionRequest(seed, mode, excluded, bonds, region, limits, required, joined, along);
    }

    public SelectionRequest withAlong(Set<GridPos> apart) {
        return new SelectionRequest(seed, mode, excluded, bonds, region, limits, required, links, apart);
    }

    boolean allows(GridPos p) {
        return !excluded.contains(p) && (region == null || region.contains(p));
    }
}
