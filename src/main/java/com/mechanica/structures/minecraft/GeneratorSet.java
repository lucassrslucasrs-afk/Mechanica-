package com.mechanica.structures.minecraft;

import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.EngineSize;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.block.Block;

/**
 * Motor a carvao que, longe das rodas e helices, so gira motores eletricos: eles viram geradores.
 *
 * @param engines a carvao
 * @param generators eletricos
 * @param turns rotacao de cada peca em relacao ao primeiro motor
 */
record GeneratorSet(List<GridPos> engines, List<GridPos> generators, Map<GridPos, Double> turns) {
    /**
     * @param sets grupos que geram energia
     * @param loose motores a carvao que nao movem nada
     */
    record Found(List<GeneratorSet> sets, Set<GridPos> loose) {}

    static Found find(AssembledStructure<BlockSnapshot> structure, Map<GridPos, EngineSize> coal, Map<GridPos, EngineSize> electric) {
        List<GeneratorSet> sets = new ArrayList<>();
        Set<GridPos> loose = new HashSet<>();
        if (coal.isEmpty() || electric.isEmpty()) {
            return new Found(sets, loose);
        }
        Map<GridPos, DriveTrace.Node> nodes = DriveBlocks.of(structure).direct();
        Set<GridPos> seen = new HashSet<>();
        for (GridPos first : coal.keySet()) {
            if (seen.contains(first)) {
                continue;
            }
            DriveTrace.Cluster c = DriveTrace.from(first, nodes::get, nodes.size() + 1);
            seen.addAll(c.turns().keySet());
            if (c.turns().keySet().stream().anyMatch(p -> moves(structure, p))) {
                continue;
            }
            List<GridPos> engines = coal.keySet().stream().filter(c.turns()::containsKey).toList();
            List<GridPos> generators = electric.keySet().stream().filter(c.turns()::containsKey).toList();
            loose.addAll(engines);
            if (!generators.isEmpty() && !c.jammed()) {
                Map<GridPos, Double> turns = new HashMap<>();
                c.turns().forEach((p, t) -> turns.put(p, t.ratio()));
                sets.add(new GeneratorSet(engines, generators, turns));
            }
        }
        return new Found(sets, loose);
    }

    private static boolean moves(AssembledStructure<BlockSnapshot> structure, GridPos p) {
        AssembledStructure.Part<BlockSnapshot> part = structure.parts().get(p);
        Block block = part == null ? null : part.block().state().getBlock();
        return block instanceof WheelBlock || block instanceof PropellerBlock || block instanceof RotorHubBlock || block instanceof ScrewBlock;
    }
}
