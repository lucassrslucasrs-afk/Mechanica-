package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.mechanical.grid.Differential;
import java.util.Arrays;
import java.util.Collections;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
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
    private final Drivetrain parts;
    private final FlightAxes axes;
    /** Um por grupo de motores ligados entre si. */
    private final List<DriveTrace.Cluster> clusters = new ArrayList<>();

    /** @param nodes tudo que passa rotacao, inclusive motores, rodas e helices */
    DriveBuilder(SortedMap<GridPos, VehicleBlock> blocks, Map<GridPos, DriveTrace.Node> nodes, Drivetrain parts, FlightAxes axes) {
        this.blocks = blocks;
        this.parts = parts;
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
        return blocks.get(wheel).wheel().tire().radius();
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
        List<GridPos> places = new ArrayList<>();
        List<Double> treads = new ArrayList<>(); // m que cada pneu anda por radiano do primeiro bloco
        double efficiency = 0.0;
        boolean jammed = cluster.jammed();
        for (int i = 0; i < wheels.size(); i++) {
            DriveTrace.Turn t = cluster.turns().get(wheels.get(i));
            if (t == null || !rolls(wheels.get(i))) {
                continue;
            }
            treads.add(t.ratio() * radius(wheels.get(i)));
            places.add(wheels.get(i));
            efficiency += t.efficiency();
            driven.add(i);
        }
        if (driven.isEmpty()) {
            return null;
        }
        List<Branches> dividers = dividers(cluster, places);
        // no mesmo chao todos os pneus andam o mesmo tanto: engrenados de outro jeito, ou de outro tamanho, um segura o outro, a nao ser que
        // um distribuidor separe os dois eixos
        Branches center = same(treads, all(treads)) ? null : dividers.stream().filter(b -> b.divider.kind() == Differential.DISTRIBUTOR && b.left.size() + b.right.size() == treads.size()
                && same(treads, b.left) && same(treads, b.right)).findFirst().orElse(null);
        jammed |= center == null && !same(treads, all(treads));
        double[] shares = shares(treads, dividers);
        double tread = treads.get(0);
        if (center != null) {
            double s = center.divider.share();
            tread = Math.signum(tread) / (s / Math.abs(treads.get(center.left.get(0))) + (1.0 - s) / Math.abs(treads.get(center.right.get(0))));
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
            double middle = tread;
            cluster.turns().forEach((pos, t) -> { // rad/s por m/s
                double own = center == null ? middle : center.leftBlocks.contains(pos) ? treads.get(center.left.get(0)) : center.rightBlocks.contains(pos) ? treads.get(center.right.get(0)) : middle;
                turns.put(pos, side() / own * t.ratio());
            });
        }
        double limit = jammed ? Double.POSITIVE_INFINITY : limit(cluster, places, shares, dividers, tread);
        return new DriveLine(watts * efficiency, Math.min(force, limit) * efficiency, top, driven, jammed, turns, Arrays.stream(shares).boxed().toList(),
                dividers.stream().map(b -> new DriveLine.Split(b.divider.kind(), b.left, b.right)).toList(), force / limit);
    }

    /**
     * Os dois lados de um diferencial.
     *
     * @param left rodas, pela ordem em que o motor as alcanca
     */
    private record Branches(GridPos pos, Drivetrain.Divider divider, List<Integer> left, List<Integer> right, Set<GridPos> leftBlocks, Set<GridPos> rightBlocks) {}

    /** Os diferenciais com rodas dos dois lados; o que estiver com os lados ligados um no outro por fora nao divide nada. */
    private List<Branches> dividers(DriveTrace.Cluster cluster, List<GridPos> places) {
        List<Branches> out = new ArrayList<>();
        new TreeMap<>(parts.dividers()).forEach((pos, d) -> {
            if (!cluster.turns().containsKey(pos) || d.kind() == Differential.TRANSFER_CASE) {
                return;
            }
            Set<GridPos> left = beyond(pos, d.left());
            Set<GridPos> right = beyond(pos, d.right());
            List<Integer> a = in(places, left);
            List<Integer> b = in(places, right);
            boolean engine = Stream.of(left, right).flatMap(Set::stream).anyMatch(p -> blocks.get(p) != null && blocks.get(p).kind() == VehicleBlock.Kind.ENGINE);
            if (!engine && !a.isEmpty() && !b.isEmpty() && Collections.disjoint(a, b)) {
                out.add(new Branches(pos, d, a, b, left, right));
            }
        });
        return out;
    }

    /** Tudo que gira depois deste lado da peca, sem passar por ela. */
    private Set<GridPos> beyond(GridPos pos, Face side) {
        GridPos next = pos.relative(side);
        DriveTrace.Node there = nodes.get(next);
        return there == null || !there.ends().containsKey(side.opposite()) ? Set.of() : DriveTrace.from(next, p -> p.equals(pos) ? null : nodes.get(p), nodes.size() + 1).turns().keySet();
    }

    private static List<Integer> in(List<GridPos> places, Set<GridPos> some) {
        return IntStream.range(0, places.size()).filter(i -> some.contains(places.get(i))).boxed().toList();
    }

    private static List<Integer> all(List<Double> treads) {
        return IntStream.range(0, treads.size()).boxed().toList();
    }

    private static boolean same(List<Double> treads, List<Integer> some) {
        double first = treads.get(some.get(0));
        return some.stream().allMatch(i -> Math.abs(treads.get(i) - first) <= TOLERANCE * Math.abs(first));
    }

    /** Parte da forca de cada roda: igual entre elas, a nao ser que um distribuidor mande outra coisa. */
    private static double[] shares(List<Double> treads, List<Branches> dividers) {
        double[] out = new double[treads.size()];
        Arrays.fill(out, 1.0 / out.length);
        for (Branches b : dividers) {
            if (b.divider.kind() == Differential.DISTRIBUTOR) {
                double whole = Stream.of(b.left, b.right).flatMap(List::stream).mapToDouble(i -> out[i]).sum();
                // o mesmo torque empurra mais numa roda menor
                double left = b.divider.share() / Math.abs(treads.get(b.left.get(0)));
                double right = (1.0 - b.divider.share()) / Math.abs(treads.get(b.right.get(0)));
                b.left.forEach(i -> out[i] = whole * left / (left + right) / b.left.size());
                b.right.forEach(i -> out[i] = whole * right / (left + right) / b.right.size());
            }
        }
        return out;
    }

    /** Forca (N) em que a primeira peca do caminho chega ao torque que aguenta. */
    private double limit(DriveTrace.Cluster cluster, List<GridPos> places, double[] shares, List<Branches> dividers, double tread) {
        double out = Double.POSITIVE_INFINITY;
        Set<GridPos> motors = new HashSet<>(cluster.turns().keySet());
        motors.removeIf(p -> blocks.get(p) == null || blocks.get(p).kind() != VehicleBlock.Kind.ENGINE);
        for (Map.Entry<GridPos, Double> e : parts.limits().entrySet()) {
            GridPos pos = e.getKey();
            if (!cluster.turns().containsKey(pos)) {
                continue;
            }
            Branches own = dividers.stream().filter(b -> b.pos.equals(pos)).findFirst().orElse(null);
            double carried = 0.0; // parte da forca que passa por ela
            if (own != null) {
                carried = Stream.of(own.left, own.right).flatMap(List::stream).mapToDouble(i -> shares[i]).sum();
            } else {
                Set<GridPos> without = new HashSet<>();
                for (GridPos m : motors) {
                    without.addAll(DriveTrace.from(m, p -> p.equals(pos) ? null : nodes.get(p), nodes.size() + 1).turns().keySet());
                }
                for (int i = 0; i < places.size(); i++) {
                    carried += without.contains(places.get(i)) ? 0.0 : shares[i];
                }
            }
            if (carried > 0.0) {
                out = Math.min(out, e.getValue() * Math.abs(cluster.turns().get(pos).ratio() / tread) / carried);
            }
        }
        return out;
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
        return steered(false);
    }

    /** Rodas a que o volante so chega passando por uma caixa de direcao. */
    Set<GridPos> geared() {
        Set<GridPos> out = steered();
        out.removeAll(steered(true));
        return out;
    }

    /** Rodas presas por um terminal de direcao. @param steered as que o painel comanda */
    Set<GridPos> tied(Set<GridPos> steered) {
        Set<GridPos> out = new HashSet<>();
        for (GridPos pos : steered) {
            for (Face f : Face.values()) {
                VehicleBlock b = blocks.get(pos.relative(f));
                if (blocks.get(pos).kind() == VehicleBlock.Kind.WHEEL && b != null && b.kind() == VehicleBlock.Kind.TIE_ROD && !outside(pos, f)) {
                    out.add(pos);
                }
            }
        }
        return out;
    }

    /** O que gira com um diferencial para esteiras que o painel comanda. */
    Set<GridPos> crossed() {
        Set<GridPos> found = new HashSet<>();
        steered(false, found);
        Set<GridPos> out = new HashSet<>();
        found.forEach(p -> out.addAll(DriveTrace.from(p, nodes::get, nodes.size() + 1).turns().keySet()));
        return out;
    }

    /** O que gira com os motores a oleo de um circuito cujo distribuidor o painel comanda: cada lado tem a valvula dele. */
    Set<GridPos> oiled() {
        Set<GridPos> wired = wired();
        Set<GridPos> out = new HashSet<>();
        for (Hydraulics.Circuit c : Hydraulics.trace(blocks)) {
            if (Hydraulics.commanded(c, wired)) {
                c.motors().stream().filter(nodes::containsKey).forEach(p -> out.addAll(DriveTrace.from(p, nodes::get, nodes.size() + 1).turns().keySet()));
            }
        }
        return out;
    }

    /** Articulacoes, distribuidores e direcoes hidraulicas em que uma barra, ou o proprio painel, encosta. */
    Set<GridPos> wired() {
        Set<GridPos> out = new HashSet<>();
        steered(false, new HashSet<>(), out);
        return out;
    }

    /** Articulacoes e bombas na mesma linha de eixos que um motor. */
    Set<GridPos> powered() {
        Set<GridPos> out = new HashSet<>(of(VehicleBlock.Kind.JOINT));
        out.addAll(of(VehicleBlock.Kind.HYDRAULIC));
        out.removeIf(p -> nodes.get(p) == null || DriveTrace.from(p, nodes::get, nodes.size() + 1).turns().keySet().stream().noneMatch(q -> blocks.containsKey(q) && blocks.get(q).kind() == VehicleBlock.Kind.ENGINE));
        return out;
    }

    private Set<GridPos> steered(boolean direct) {
        return steered(direct, new HashSet<>());
    }

    /** @param direct como se nao houvesse caixas de direcao @param cross recebe os diferenciais para esteiras que uma barra toca */
    private Set<GridPos> steered(boolean direct, Set<GridPos> cross) {
        return steered(direct, cross, new HashSet<>());
    }

    /** @param wired recebe as articulacoes a que os comandos chegam */
    private Set<GridPos> steered(boolean direct, Set<GridPos> cross, Set<GridPos> wired) {
        Set<GridPos> out = new HashSet<>();
        Set<GridPos> seen = new HashSet<>(of(VehicleBlock.Kind.COCKPIT));
        ArrayDeque<GridPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            GridPos pos = open.poll();
            boolean rod = blocks.get(pos).links();
            for (Face f : Face.values()) {
                GridPos to = pos.relative(f);
                VehicleBlock b = blocks.get(to);
                if (rod && along(blocks.get(pos), f) && parts.dividers().containsKey(to) && parts.dividers().get(to).kind() == Differential.TRACK) {
                    cross.add(to);
                }
                if (b == null || !along(blocks.get(pos), f) || !along(b, f) || direct && b.kind() == VehicleBlock.Kind.STEERING_BOX) {
                    continue;
                }
                if (b.kind() == VehicleBlock.Kind.JOINT || b.kind() == VehicleBlock.Kind.HYDRAULIC) {
                    wired.add(to);
                }
                if (b.links() && seen.add(to)) {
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

    /** Um eixo de direcao so liga pelas pontas. */
    private static boolean along(VehicleBlock b, Face side) {
        return b.kind() != VehicleBlock.Kind.STEERING_SHAFT || b.facing() == side || b.facing() == side.opposite();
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
