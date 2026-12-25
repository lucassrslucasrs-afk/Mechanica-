package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Que radiadores esfriam cada motor: os encostados nele e os encostados nesses. */
public final class EngineCooling {
    private EngineCooling() {}

    /**
     * Um grupo de radiadores que encosta em varios motores se divide conforme o calor de cada um.
     *
     * @param radiators W/K de cada radiador
     * @return W/K que cada motor recebe
     */
    public static Map<GridPos, Double> share(Map<GridPos, EngineSize> engines, Map<GridPos, Double> radiators) {
        Map<GridPos, Double> out = new HashMap<>();
        engines.keySet().forEach(p -> out.put(p, 0.0));
        Set<GridPos> seen = new HashSet<>();
        for (GridPos first : radiators.keySet()) {
            if (!seen.add(first)) {
                continue;
            }
            double group = 0.0;
            Set<GridPos> touched = new HashSet<>();
            ArrayDeque<GridPos> open = new ArrayDeque<>(Set.of(first));
            while (!open.isEmpty()) {
                GridPos p = open.poll();
                group += radiators.get(p);
                for (Face f : Face.values()) {
                    GridPos next = p.relative(f);
                    if (engines.containsKey(next) && engines.get(next).needsCare()) {
                        touched.add(next);
                    } else if (radiators.containsKey(next) && seen.add(next)) {
                        open.add(next);
                    }
                }
            }
            double heat = touched.stream().mapToDouble(p -> engines.get(p).heatWatts(1.0)).sum();
            for (GridPos p : touched) {
                out.merge(p, group * engines.get(p).heatWatts(1.0) / heat, Double::sum);
            }
        }
        return out;
    }
}
