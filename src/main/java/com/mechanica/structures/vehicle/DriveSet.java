package com.mechanica.structures.vehicle;

import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Como a forca chega as rodas em cada marcha e com a embreagem solta.
 *
 * @param gears da mais forte para a mais rapida; uma so se nenhuma caixa muda a relacao das rodas
 * @param released com as embreagens soltas; nulo se nenhuma solta nada
 * @param cut motores de helice que param com as embreagens soltas, pelo indice em {@link VehicleParts#engines}
 */
public record DriveSet(List<State> gears, State released, Set<Integer> cut) {
    /**
     * @param lines motores ligados a rodas
     * @param coasting rotacao (rad/s) por m/s de cada bloco preso so a rodas, sem motor
     */
    public record State(List<DriveLine> lines, Map<GridPos, Double> coasting) {
        public State {
            lines = List.copyOf(lines);
            coasting = Map.copyOf(coasting);
        }
    }

    public DriveSet {
        gears = List.copyOf(gears);
        cut = Set.copyOf(cut);
        if (gears.isEmpty()) {
            throw new IllegalArgumentException("gears vazio");
        }
    }

    static DriveSet fixed(List<DriveLine> lines) {
        return new DriveSet(List.of(new State(lines, Map.of())), null, Set.of());
    }
}
