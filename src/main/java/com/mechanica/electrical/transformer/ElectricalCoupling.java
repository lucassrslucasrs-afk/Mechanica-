package com.mechanica.electrical.transformer;

import com.mechanica.electrical.ElectricalNetwork;
import java.util.List;

/** Resolve uma rede com transformadores por varreduras de relaxacao ate convergir. */
public final class ElectricalCoupling {
    /** Resultado: numero de varreduras e se convergiu. */
    public record Result(int sweeps, boolean converged, double lastDeltaWatts) {}

    private ElectricalCoupling() {}

    public static Result solve(ElectricalNetwork network, List<TransformerLink> links, double toleranceWatts, int maxSweeps) {
        network.solve();
        double delta = 0.0;
        for (int sweep = 1; sweep <= maxSweeps; sweep++) {
            delta = 0.0;
            for (TransformerLink link : links) {
                delta = Math.max(delta, link.step());
            }
            // varredura no sentido inverso acelera a propagacao em cadeias de transformadores
            for (int i = links.size() - 1; i >= 0; i--) {
                delta = Math.max(delta, links.get(i).step());
            }
            if (delta <= toleranceWatts) {
                return new Result(sweep, true, delta);
            }
        }
        return new Result(maxSweeps, false, delta);
    }
}
