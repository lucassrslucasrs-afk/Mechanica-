package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tudo que passa rotacao num veiculo, com o que o piloto comanda.
 *
 * @param nodes inclusive motores, rodas, helices, embreagens e caixas de marchas
 * @param clutches lado de saida de cada embreagem
 * @param gearboxes lado de saida de cada caixa de marchas
 */
public record Drivetrain(Map<GridPos, DriveTrace.Node> nodes, Map<GridPos, Face> clutches, Map<GridPos, Face> gearboxes) {
    /** Rotacao da saida dividida pela da entrada, da marcha mais forte para a mais rapida. */
    static final List<Double> RATIOS = List.of(0.35, 0.6, 1.0, 1.7, 2.8);
    private static final double DIRECT = 1.0;
    private static final double GEARBOX_EFFICIENCY = 0.95;

    public Drivetrain {
        nodes = Map.copyOf(nodes);
        clutches = Map.copyOf(clutches);
        gearboxes = Map.copyOf(gearboxes);
    }

    /** Sem embreagem nem marchas. */
    static Drivetrain fixed(Map<GridPos, DriveTrace.Node> nodes) {
        return new Drivetrain(nodes, Map.of(), Map.of());
    }

    /** As pecas com todas as caixas nesta marcha. */
    Map<GridPos, DriveTrace.Node> with(double ratio, boolean engaged) {
        Map<GridPos, DriveTrace.Node> out = new HashMap<>(nodes);
        clutches.forEach((pos, side) -> turn(out, pos, side, engaged ? Transmission.DIRECT : Transmission.RELEASED));
        gearboxes.forEach((pos, side) -> turn(out, pos, side, new Transmission(ratio, GEARBOX_EFFICIENCY, true)));
        return out;
    }

    Map<GridPos, DriveTrace.Node> direct() {
        return with(DIRECT, true);
    }

    private static void turn(Map<GridPos, DriveTrace.Node> nodes, GridPos pos, Face side, Transmission t) {
        nodes.computeIfPresent(pos, (p, old) -> {
            Map<Face, Transmission> ends = new HashMap<>(old.ends());
            ends.put(side, t);
            return new DriveTrace.Node(ends, old.cog(), old.belt(), old.beltEfficiency(), old.out());
        });
    }
}
