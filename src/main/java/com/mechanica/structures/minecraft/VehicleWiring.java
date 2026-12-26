package com.mechanica.structures.minecraft;

import com.mechanica.electrical.minecraft.WireEnd;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Que baterias alimentam que motores num veiculo montado, seguindo os cabos. Encostar nao basta: os terminais so aceitam cabo. */
final class VehicleWiring {
    /**
     * Tudo que esta no mesmo pedaco de fio.
     *
     * @param motors quantos cabos chegam em cada motor, inclusive nos que geram
     */
    record Circuit(Set<GridPos> batteries, Map<GridPos, Integer> motors) {}

    private VehicleWiring() {}

    static List<Circuit> trace(AssembledStructure<BlockSnapshot> structure, Predicate<GridPos> battery, Predicate<GridPos> motor) {
        List<Circuit> out = new ArrayList<>();
        Set<GridPos> seen = new HashSet<>();
        structure.parts().forEach((start, part) -> {
            if (!WireEnd.conducts(part.block().state()) || !seen.add(start)) {
                return;
            }
            Circuit circuit = new Circuit(new LinkedHashSet<>(), new LinkedHashMap<>());
            ArrayDeque<GridPos> open = new ArrayDeque<>(Set.of(start));
            while (!open.isEmpty()) {
                GridPos p = open.poll();
                for (Direction d : Direction.values()) {
                    GridPos next = new GridPos(p.x() + d.getStepX(), p.y() + d.getStepY(), p.z() + d.getStepZ());
                    BlockState there = joined(structure, p, next, d);
                    if (there == null) {
                        continue;
                    }
                    if (WireEnd.conducts(there)) {
                        if (seen.add(next)) {
                            open.add(next);
                        }
                    } else if (battery.test(next)) {
                        circuit.batteries().add(next);
                    } else if (motor.test(next)) {
                        circuit.motors().merge(next, 1, Integer::sum);
                    }
                }
            }
            if (!circuit.motors().isEmpty() && circuit.batteries().size() + circuit.motors().size() > 1) {
                out.add(circuit);
            }
        });
        return out;
    }

    /** O bloco vizinho, se os dois tem contato um para o outro; nulo se nao. */
    private static BlockState joined(AssembledStructure<BlockSnapshot> structure, GridPos from, GridPos to, Direction side) {
        AssembledStructure.Part<BlockSnapshot> next = structure.parts().get(to);
        if (next == null) {
            return null;
        }
        BlockState here = structure.parts().get(from).block().state();
        BlockState there = next.block().state();
        return here.getBlock() instanceof WireEnd a && a.hasWireEnd(here, side) && there.getBlock() instanceof WireEnd b && b.hasWireEnd(there, side.getOpposite()) ? there : null;
    }
}
