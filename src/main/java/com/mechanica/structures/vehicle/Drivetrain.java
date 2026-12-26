package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * Tudo que passa rotacao num veiculo, com o que o piloto comanda.
 *
 * @param nodes inclusive motores, rodas, helices, embreagens e caixas de marchas
 * @param clutches lado de saida de cada embreagem
 * @param gearboxes lado de saida de cada caixa de marchas
 * @param heavy quais delas sao pesadas: mais marchas, e uma primeira bem mais forte
 */
public record Drivetrain(Map<GridPos, DriveTrace.Node> nodes, Map<GridPos, Face> clutches, Map<GridPos, Face> gearboxes, Set<GridPos> heavy) {
    /** Rotacao da saida dividida pela da entrada, da marcha mais forte para a mais rapida. */
    static final List<Double> RATIOS = List.of(0.35, 0.6, 1.0, 1.7, 2.8);
    static final List<Double> HEAVY_RATIOS = List.of(0.18, 0.3, 0.5, 0.8, 1.25, 2.0, 3.2);
    private static final double DIRECT = 1.0;
    private static final double GEARBOX_EFFICIENCY = 0.95;
    private static final double HEAVY_EFFICIENCY = 0.97;

    public Drivetrain {
        nodes = Map.copyOf(nodes);
        clutches = Map.copyOf(clutches);
        gearboxes = Map.copyOf(gearboxes);
        heavy = Set.copyOf(heavy);
    }

    public Drivetrain(Map<GridPos, DriveTrace.Node> nodes, Map<GridPos, Face> clutches, Map<GridPos, Face> gearboxes) {
        this(nodes, clutches, gearboxes, Set.of());
    }

    /** Sem embreagem nem marchas. */
    static Drivetrain fixed(Map<GridPos, DriveTrace.Node> nodes) {
        return new Drivetrain(nodes, Map.of(), Map.of());
    }

    /** Quantas marchas a alavanca tem: as da caixa que tem mais. */
    int gears() {
        return gearboxes.isEmpty() ? 0 : heavy.isEmpty() ? RATIOS.size() : HEAVY_RATIOS.size();
    }

    /** As pecas com todas as caixas nesta marcha; uma caixa comum junto de uma pesada repete algumas das dela. */
    Map<GridPos, DriveTrace.Node> inGear(int gear) {
        int common = Math.round((float) gear * (RATIOS.size() - 1) / (gears() - 1));
        return with(p -> heavy.contains(p) ? HEAVY_RATIOS.get(gear) : RATIOS.get(common), true);
    }

    private Map<GridPos, DriveTrace.Node> with(ToDoubleFunction<GridPos> ratio, boolean engaged) {
        Map<GridPos, DriveTrace.Node> out = new HashMap<>(nodes);
        clutches.forEach((pos, side) -> turn(out, pos, side, engaged ? Transmission.DIRECT : Transmission.RELEASED));
        gearboxes.forEach((pos, side) -> turn(out, pos, side, new Transmission(ratio.applyAsDouble(pos), heavy.contains(pos) ? HEAVY_EFFICIENCY : GEARBOX_EFFICIENCY, true)));
        return out;
    }

    public Map<GridPos, DriveTrace.Node> direct() {
        return with(p -> DIRECT, true);
    }

    /** Com as embreagens soltas. */
    Map<GridPos, DriveTrace.Node> released() {
        return with(p -> DIRECT, false);
    }

    private static void turn(Map<GridPos, DriveTrace.Node> nodes, GridPos pos, Face side, Transmission t) {
        nodes.computeIfPresent(pos, (p, old) -> {
            Map<Face, Transmission> ends = new HashMap<>(old.ends());
            ends.put(side, t);
            return new DriveTrace.Node(ends, old.cog(), old.belt(), old.beltEfficiency(), old.out());
        });
    }
}
