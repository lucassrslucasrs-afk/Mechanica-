package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import org.joml.Vector3d;

/** Descobre que rodas e helices cada motor gira, por eixos e engrenagens, e o que o painel comanda, por barras de direcao. */
final class DriveBuilder {
    /** Giro ate onde o motor faz toda a forca, e giro maximo (rad/s). */
    static final double RATED_OMEGA = 40.0;
    static final double MAX_OMEGA = 60.0;
    private static final double TOLERANCE = 1.0e-6;

    private final SortedMap<GridPos, VehicleBlock> blocks;
    private final Map<GridPos, DriveTrace.Node> nodes;
    private final FlightAxes axes;
    /** Um por grupo de motores ligados entre si. */
    private final List<DriveTrace.Cluster> clusters = new ArrayList<>();

    /** @param nodes tudo que passa rotacao, inclusive motores, rodas e helices */
    DriveBuilder(SortedMap<GridPos, VehicleBlock> blocks, Map<GridPos, DriveTrace.Node> nodes, FlightAxes axes) {
        this.blocks = blocks;
        this.nodes = nodes;
        this.axes = axes;
        Set<GridPos> done = new HashSet<>();
        for (GridPos pos : of(VehicleBlock.Kind.ENGINE)) {
            if (!done.contains(pos)) {
                DriveTrace.Cluster cluster = DriveTrace.from(pos, nodes::get, nodes.size() + 1);
                done.addAll(cluster.turns().keySet());
                clusters.add(cluster);
            }
        }
    }

    /** @param wheels rodas na ordem dos indices */
    List<DriveLine> lines(List<GridPos> wheels) {
        return clusters.stream().map(c -> line(c, wheels)).filter(Objects::nonNull).toList();
    }

    /** Rotacao por m/s do que gira so com as rodas: do lado delas de uma embreagem solta. */
    Map<GridPos, Double> coasting(List<GridPos> wheels) {
        Map<GridPos, Double> out = new HashMap<>();
        for (GridPos wheel : wheels) {
            if (out.containsKey(wheel) || !rolls(wheel) || clusters.stream().anyMatch(c -> c.turns().containsKey(wheel))) {
                continue;
            }
            DriveTrace.Cluster c = DriveTrace.from(wheel, nodes::get, nodes.size() + 1);
            if (!c.jammed()) {
                c.turns().forEach((pos, t) -> out.put(pos, side() / radius(wheel) * t.ratio()));
            }
        }
        return out;
    }

    /** +1 se uma roda que anda para a frente gira no sentido positivo do eixo dela, ou -1. */
    private double side() {
        Vector3d side = new Vector3d(axes.up()).cross(axes.forward());
        return side.x + side.y + side.z;
    }

    private double radius(GridPos wheel) {
        return blocks.get(wheel).wheel().size().radius();
    }

    /** Os motores de cada grupo repartem a potencia entre as helices dele. */
    List<PropellerLine> propellers() {
        List<PropellerLine> out = new ArrayList<>();
        for (DriveTrace.Cluster cluster : clusters) {
            List<GridPos> driven = of(VehicleBlock.Kind.PROPELLER).stream().filter(cluster.turns()::containsKey).toList();
            if (driven.isEmpty()) {
                continue;
            }
            double installed = of(VehicleBlock.Kind.ENGINE).stream().filter(cluster.turns()::containsKey).mapToDouble(p -> blocks.get(p).watts()).sum();
            double wanted = driven.stream().mapToDouble(p -> blocks.get(p).propeller().maxWatts() / cluster.turns().get(p).efficiency()).sum(); // com as perdas do caminho
            Map<GridPos, Double> ratios = new HashMap<>();
            cluster.turns().forEach((pos, t) -> ratios.put(pos, t.ratio()));
            out.add(new PropellerLine(driven, Math.min(1.0, installed / wanted), cluster.jammed(), ratios));
        }
        return out;
    }

    /** Nulo se nenhuma roda esta ligada. */
    private DriveLine line(DriveTrace.Cluster cluster, List<GridPos> wheels) {
        List<Integer> driven = new ArrayList<>();
        double tread = Double.NaN; // m que o pneu anda por radiano do primeiro bloco
        double efficiency = 0.0;
        boolean jammed = cluster.jammed();
        for (int i = 0; i < wheels.size(); i++) {
            DriveTrace.Turn t = cluster.turns().get(wheels.get(i));
            if (t == null || !rolls(wheels.get(i))) {
                continue;
            }
            // no mesmo chao todos os pneus andam o mesmo tanto: engrenados de outro jeito, ou de outro tamanho, um segura o outro
            double each = t.ratio() * radius(wheels.get(i));
            jammed |= !driven.isEmpty() && Math.abs(each - tread) > TOLERANCE * Math.abs(tread);
            tread = driven.isEmpty() ? each : tread;
            efficiency += t.efficiency();
            driven.add(i);
        }
        if (driven.isEmpty()) {
            return null;
        }
        double watts = 0.0;
        double force = 0.0;
        double top = Double.POSITIVE_INFINITY;
        for (Map.Entry<GridPos, DriveTrace.Turn> e : cluster.turns().entrySet()) {
            VehicleBlock b = blocks.get(e.getKey());
            if (b != null && b.kind() == VehicleBlock.Kind.ENGINE) {
                double turns = Math.abs(e.getValue().ratio() / tread); // radianos do motor por metro
                watts += b.watts();
                force += b.watts() * b.grip() / RATED_OMEGA * turns;
                top = Math.min(top, MAX_OMEGA / turns);
            }
        }
        efficiency /= driven.size();
        Map<GridPos, Double> turns = new HashMap<>();
        if (!jammed) {
            double first = side() / tread; // rad/s do primeiro bloco por m/s
            cluster.turns().forEach((pos, t) -> turns.put(pos, first * t.ratio()));
        }
        return new DriveLine(watts * efficiency, force * efficiency, top, driven, jammed, turns);
    }

    /** O eixo da roda precisa ficar de lado, senao ela so arrasta. */
    private boolean rolls(GridPos wheel) {
        if (!nodes.containsKey(wheel)) { // trem de pouso: nenhum eixo o gira
            return false;
        }
        Face end = nodes.get(wheel).ends().keySet().iterator().next();
        GridPos d = new GridPos(0, 0, 0).relative(end);
        return Math.abs(new Vector3d(d.x(), d.y(), d.z()).dot(axes.right())) > 0.5;
    }

    /**
     * Rodas, lemes e superficies de controle ligadas a um painel por barras de direcao. Na roda, a barra pode chegar por qualquer lado, menos o
     * de fora. Superficies encostadas e na mesma posicao sao uma peca so: basta ligar uma.
     */
    Set<GridPos> steered() {
        Set<GridPos> out = new HashSet<>();
        Set<GridPos> seen = new HashSet<>(of(VehicleBlock.Kind.COCKPIT));
        ArrayDeque<GridPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            GridPos pos = open.poll();
            boolean rod = blocks.get(pos).kind() == VehicleBlock.Kind.STEERING_ROD;
            for (Face f : Face.values()) {
                GridPos to = pos.relative(f);
                VehicleBlock b = blocks.get(to);
                if (b == null) {
                    continue;
                }
                if (b.kind() == VehicleBlock.Kind.STEERING_ROD && seen.add(to)) {
                    open.add(to);
                } else if (rod && (b.kind() == VehicleBlock.Kind.WHEEL && !outside(to, f.opposite()) || b.kind() == VehicleBlock.Kind.RUDDER)) {
                    out.add(to);
                    // lemes empilhados viram juntos
                    for (Face up : b.kind() == VehicleBlock.Kind.RUDDER ? new Face[] {Face.UP, Face.DOWN} : new Face[0]) {
                        for (GridPos next = to.relative(up); blocks.get(next) != null && blocks.get(next).kind() == VehicleBlock.Kind.RUDDER; next = next.relative(up)) {
                            out.add(next);
                        }
                    }
                } else if (rod && b.kind() == VehicleBlock.Kind.CONTROL_SURFACE) {
                    addPanel(to, out);
                }
            }
        }
        return out;
    }

    private void addPanel(GridPos start, Set<GridPos> out) {
        ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            GridPos pos = open.poll();
            if (out.add(pos)) {
                for (Face f : Face.values()) {
                    VehicleBlock b = blocks.get(pos.relative(f));
                    if (b != null && b.kind() == VehicleBlock.Kind.CONTROL_SURFACE && b.upright() == blocks.get(start).upright()) {
                        open.add(pos.relative(f));
                    }
                }
            }
        }
    }

    private boolean outside(GridPos wheel, Face side) {
        return nodes.containsKey(wheel) && nodes.get(wheel).ends().containsKey(side.opposite());
    }

    private Collection<GridPos> of(VehicleBlock.Kind kind) {
        return blocks.entrySet().stream().filter(e -> e.getValue().kind() == kind).map(Map.Entry::getKey).toList();
    }
}
