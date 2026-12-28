package com.mechanica.structures.vehicle;

import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;

import java.util.Comparator;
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
 * @param kinds modelo de cada caixa
 * @param dividers diferenciais e distribuidores
 * @param limits torque que cada peca aguenta na entrada (N m), das que tem limite
 * @param cushions acoplamentos: seguram parte da forca durante a troca
 */
public record Drivetrain(Map<GridPos, DriveTrace.Node> nodes, Map<GridPos, Face> clutches, Map<GridPos, Face> gearboxes, Map<GridPos, GearboxKind> kinds,
                         Map<GridPos, Divider> dividers, Map<GridPos, Double> limits, Set<GridPos> cushions) {
    /** Marchas da caixa comum. */
    static final List<Double> RATIOS = GearboxKind.COMMON.ratios();
    private static final double DIRECT = 1.0;

    /**
     * Um diferencial no lugar dele.
     *
     * @param share parte do torque para {@code left}
     */
    public record Divider(Differential kind, Face left, Face right, double share) {}

    public Drivetrain {
        nodes = Map.copyOf(nodes);
        clutches = Map.copyOf(clutches);
        gearboxes = Map.copyOf(gearboxes);
        kinds = Map.copyOf(kinds);
        dividers = Map.copyOf(dividers);
        limits = Map.copyOf(limits);
        cushions = Set.copyOf(cushions);
    }

    /** So com o variador e a caixa pesada. */
    Drivetrain(Map<GridPos, DriveTrace.Node> nodes, Map<GridPos, Face> clutches, Map<GridPos, Face> gearboxes, Set<GridPos> heavy) {
        this(nodes, clutches, gearboxes, kinds(gearboxes.keySet(), heavy), Map.of(), Map.of(), Set.of());
    }

    private static Map<GridPos, GearboxKind> kinds(Set<GridPos> boxes, Set<GridPos> heavy) {
        Map<GridPos, GearboxKind> out = new HashMap<>();
        boxes.forEach(p -> out.put(p, heavy.contains(p) ? GearboxKind.HEAVY : GearboxKind.COMMON));
        return out;
    }

    /** Sem embreagem nem marchas. */
    static Drivetrain fixed(Map<GridPos, DriveTrace.Node> nodes) {
        return new Drivetrain(nodes, Map.of(), Map.of(), Set.of());
    }

    /** A caixa que a alavanca segue: a que tem mais marchas. Nulo se nao ha nenhuma. */
    GearboxKind lead() {
        return gearboxes.keySet().stream().map(kinds::get).max(Comparator.<GearboxKind>comparingInt(k -> k.ratios().size()).thenComparing(Comparator.naturalOrder())).orElse(null);
    }

    /** Alguma caixa so troca na mao: ninguem troca por ela. */
    boolean byHand() {
        return gearboxes.keySet().stream().anyMatch(p -> !kinds.get(p).automatic());
    }

    /** Quantas marchas a alavanca tem. */
    int gears() {
        return gearboxes.isEmpty() ? 0 : lead().ratios().size();
    }

    /** As pecas com todas as caixas nesta marcha; uma caixa com menos marchas repete algumas das dela. */
    Map<GridPos, DriveTrace.Node> inGear(int gear) {
        int most = gears() - 1;
        return with(p -> {
            List<Double> ratios = kinds.get(p).ratios();
            return ratios.get(Math.round((float) gear * (ratios.size() - 1) / most));
        }, true);
    }

    private Map<GridPos, DriveTrace.Node> with(ToDoubleFunction<GridPos> ratio, boolean engaged) {
        Map<GridPos, DriveTrace.Node> out = new HashMap<>(nodes);
        clutches.forEach((pos, side) -> turn(out, pos, side, engaged ? Transmission.DIRECT : Transmission.RELEASED));
        gearboxes.forEach((pos, side) -> turn(out, pos, side, new Transmission(ratio.applyAsDouble(pos), kinds.get(pos).efficiency(), true)));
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
