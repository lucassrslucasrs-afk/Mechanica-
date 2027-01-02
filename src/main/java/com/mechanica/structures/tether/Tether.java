package com.mechanica.structures.tether;

import com.mechanica.structures.selection.GridPos;
import java.util.UUID;

/**
 * Uma ligacao salva: as duas pontas e o comprimento. Cada ponta esta num bloco do mundo ou num bloco de uma estrutura montada
 * (pela posicao dentro dela), e muda de um para o outro quando a estrutura e montada ou desmontada.
 *
 * @param length comprimento do cabo ou da barra, ou repouso da mola (m)
 */
public record Tether(UUID id, TetherKind kind, End a, End b, double length) {
    /**
     * Uma ponta.
     *
     * @param structure estrutura montada, ou nulo para o mundo
     * @param pos posicao no mundo, ou dentro da estrutura
     */
    public record End(UUID structure, GridPos pos) {
        public static End world(GridPos pos) {
            return new End(null, pos);
        }

        public boolean inWorld() {
            return structure == null;
        }
    }

    public Tether withLength(double meters) {
        return new Tether(id, kind, a, b, Math.clamp(meters, 0.5, kind.maxLength()));
    }

    public Tether withEnds(End a, End b) {
        return new Tether(id, kind, a, b, length);
    }

    public boolean touches(End e) {
        return a.equals(e) || b.equals(e);
    }
}
