package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.physics.aero.Airfoil;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.ControlSurface;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.aero.FlightControls;
import com.mechanica.physics.aero.LiftingSurface;
import com.mechanica.physics.aero.StabilityAnalysis;
import com.mechanica.physics.aero.WingBlock;
import com.mechanica.physics.aero.WingBuilder;
import com.mechanica.physics.aero.WingStrip;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.buoyancy.Aerostat;
import com.mechanica.physics.buoyancy.Atmosphere;
import com.mechanica.physics.buoyancy.Compartment;
import com.mechanica.physics.buoyancy.EnvelopeFinder;
import com.mechanica.physics.buoyancy.EnvelopeSpec;
import com.mechanica.physics.buoyancy.GasCell;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.physics.propulsion.Propeller;
import com.mechanica.physics.propulsion.PropellerSpec;
import com.mechanica.physics.propulsion.RotorMount;
import com.mechanica.physics.propulsion.WheelTraction;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Le os blocos de um veiculo e monta motores, asas, rodas e envelopes. A frente e para onde o piloto olha. */
public final class VehicleBuilder {
    /** Cada helice sao dois pares de pas no mesmo cubo, um girando ao contrario do outro. */
    private static final int HALVES = 2;
    private static final int BLADES = 2;
    private static final double CHORD = 0.08;
    /** Passo em relacao ao diametro: curto para pairar, longo para voar depressa. */
    private static final double HOVER_PITCH = 0.6;
    private static final double CRUISE_PITCH = 1.0;
    private static final double CRUISE_SPEED = 25.0;
    private static final double INERTIA_PER_THRUST = 2.0e-4;
    private static final double MAX_RPM = 6000.0;
    /** Parte movel da superficie de controle. */
    private static final double FLAP = 0.4;
    private static final double MAX_DEFLECTION = 0.4;
    private static final double DEFLECTION_RATE = 2.0;
    private static final double HINGE_TORQUE = 1.0e6;
    /** Uma asa e da cauda se esta ao menos isto atras do peso (m), e na metade de tras do que ha ali. */
    private static final double TAIL_FROM = 4.0;
    /** Rodas a menos disto do peso (m) ainda o deixam tombar. */
    private static final double TIP_MARGIN = 0.25;
    /** Rodas mais perto que isto do ponto de giro (m) estao no mesmo eixo que ele. */
    private static final double SAME_AXLE = 0.1;
    private static final FluidProperties HYDROGEN = new FluidProperties(FluidPhase.GAS, 0, 0.002016, 8.8e-6, 14_300, 80, 3000);

    /** Quanto mais aguenta uma roda de esteira presa numa estrutura de sustentacao. */
    private static final double BRACED = 1.25;
    /** Torque acima do que uma caixa aguenta a partir do qual vale avisar. */
    static final double OVERLOADED = 1.05;
    /** Freios frios que seguram menos que esta parte do peso sao fracos. */
    private static final double WEAK_STOP = 0.4;

    private final SortedMap<GridPos, VehicleBlock> blocks;
    private final Drivetrain drivetrain;
    /** Os blocos de cada faixa de asa, na ordem de {@link VehicleParts#wings}. */
    private final List<List<GridPos>> wingCells = new ArrayList<>();
    private final Set<GridPos> solid;
    private final MassProperties mass;
    private final FlightAxes axes;

    private VehicleBuilder(SortedMap<GridPos, VehicleBlock> blocks, Drivetrain drivetrain, Set<GridPos> solid, MassProperties mass, FlightAxes axes) {
        this.blocks = blocks;
        this.drivetrain = drivetrain;
        this.solid = solid;
        this.mass = mass;
        this.axes = axes;
    }

    /**
     * Pecas prontas e de quais blocos vieram.
     *
     * @param propellers bloco de cada motor, na ordem de {@link VehicleParts#engines}, em que cada helice aparece duas vezes, e depois na de {@link VehicleParts#screws}
     * @param lines ligacao dos motores com as helices
     * @param surfaces superficie movel de cada bloco ligado ao painel, pelo indice em {@link FlightControls}
     * @param wired articulacoes ligadas ao painel
     * @param powered articulacoes e bombas ligadas a um motor
     * @param oil circuitos de oleo, ou nulo
     */
    public record Built(VehicleParts parts, List<GridPos> propellers, List<PropellerLine> lines, Map<GridPos, Integer> surfaces, Set<GridPos> wired, Set<GridPos> powered, Hydraulics oil,
                        List<List<GridPos>> wingCells) {
        /** Um braco leva comando e forca de uma junta dele para as outras; a de chassi precisa da propria barra. */
        public Set<Joint> reached(Limbs limbs, boolean force) {
            Set<Joint> out = new HashSet<>();
            Set<GridPos> direct = force ? powered : wired;
            limbs.joints().stream().filter(j -> j.blocks().stream().anyMatch(direct::contains) || !force && oil != null && !j.kind().steered() && Hydraulics.commanded(oil.at(j.blocks()), wired)).forEach(out::add);
            return along(limbs, out);
        }

        /** O circuito de oleo de cada junta; o de uma vale para as outras do mesmo braco. */
        public Map<Joint, Set<GridPos>> oiled(Limbs limbs) {
            Map<Joint, Set<GridPos>> out = new HashMap<>();
            if (oil != null) {
                for (Joint start : limbs.joints()) {
                    if (!start.kind().steered() && oil.at(start.blocks()) != null) {
                        out.put(start, Set.copyOf(start.blocks()));
                    }
                }
                for (Joint start : List.copyOf(out.keySet())) {
                    along(limbs, new HashSet<>(Set.of(start))).forEach(j -> out.putIfAbsent(j, out.get(start)));
                }
            }
            return out;
        }

        private static Set<Joint> along(Limbs limbs, Set<Joint> out) {
            boolean more = true;
            while (more) {
                more = false;
                for (Joint j : limbs.joints()) {
                    if (!j.kind().steered() && !out.contains(j) && out.stream().anyMatch(o -> !o.kind().steered() && (o.child() == j.parent() || o.parent() == j.child() || o.parent() == j.parent()))) {
                        more = out.add(j);
                    }
                }
            }
            return out;
        }

        /** Rotacao de cada eixo que leva forca as helices (rad/s), pelo lado positivo do eixo da grade. */
        public Map<GridPos, Double> shafts() {
            Map<GridPos, Double> out = new HashMap<>();
            for (PropellerLine line : lines) {
                double effort = 0.0;
                for (GridPos p : line.propellers()) {
                    int n = propellers.indexOf(p);
                    effort = n < 0 ? effort : Math.max(effort, n < parts.engines().size() ? parts.engines().get(n).effort() : parts.screws().get(n - parts.engines().size()).effort());
                }
                double omega = DriveBuilder.RATED_OMEGA * effort; // o cubo tem reducao: o eixo gira na faixa do motor
                line.ratios().forEach((pos, ratio) -> out.put(pos, omega * ratio));
            }
            return out;
        }
    }

    /**
     * @param solid todos os blocos da estrutura
     * @param gasKg hidrogenio disponivel; so entra nos envelopes o que equilibra o peso
     */
    public static Built build(SortedMap<GridPos, VehicleBlock> blocks, Drivetrain drivetrain, Set<GridPos> solid, MassProperties mass,
                              FlightAxes axes, double gasKg) {
        return new VehicleBuilder(new TreeMap<>(blocks), drivetrain.piped(new TreeMap<>(blocks)), solid, mass, axes).build(gasKg);
    }

    private Built build(double gasKg) {
        DriveBuilder drive = drive(drivetrain.direct());
        List<PropellerLine> lines = drive.propellers();
        List<GridPos> propellers = new ArrayList<>();
        List<Engine> engines = engines(lines, propellers);
        List<Screw> screws = screws(lines, propellers);
        double watts = installedWatts(blocks);
        Map<GridPos, Integer> surfaces = new HashMap<>();
        Set<GridPos> steered = drive.steered();
        steered.removeIf(p -> blocks.get(p).kind() == VehicleBlock.Kind.WHEEL && blocks.get(p).wheel().rig() != null && !blocks.get(p).wheel().rig().kind().steers());
        Map<GridPos, WingBlock> movable = wingsOf(VehicleBlock.Kind.CONTROL_SURFACE);
        Map<GridPos, WingBlock> loose = new HashMap<>(movable);
        loose.keySet().removeAll(steered);
        // sem barra ate o painel, a superficie fica parada, como uma asa sem curvatura
        List<LiftingSurface> wings = Stream.of(wingsOf(VehicleBlock.Kind.WING), loose).flatMap(m -> WingBuilder.build(m, solid, torn()).stream()).peek(this::remember).map(WingStrip::surface).map(this::tailplane).toList();
        List<GridPos> wheels = blocks.keySet().stream().filter(p -> blocks.get(p).kind() == VehicleBlock.Kind.WHEEL).toList();
        VehicleParts parts = new VehicleParts(engines, jets(), thrusters(), count(VehicleBlock.Kind.GYRO), count(VehicleBlock.Kind.COMPRESSOR), wings, controls(movable, loose.keySet(), surfaces), aerostat(gasKg), null, wheels(wheels, steered, drive.geared(), drive.tied(steered)), screws, rudders(steered), ballast(), driveSet(drive, wheels, propellers), tracks(wheels, steered, union(drive.crossed(), drive.oiled())),
                faults(lines, !loose.isEmpty()), watts);
        return new Built(parts, List.copyOf(propellers), lines, Map.copyOf(surfaces), drive.wired(), drive.powered(), Hydraulics.of(blocks, drive.powered(), drive.wired()), List.copyOf(wingCells));
    }

    private int count(VehicleBlock.Kind kind) {
        return (int) blocks.values().stream().filter(b -> b.kind() == kind).count();
    }

    private DriveBuilder drive(Map<GridPos, DriveTrace.Node> nodes) {
        return new DriveBuilder(blocks, nodes, drivetrain, axes);
    }

    /** @param propellers bloco de cada motor de helice */
    private DriveSet driveSet(DriveBuilder direct, List<GridPos> wheels, List<GridPos> propellers) {
        DriveSet.State plain = state(direct, wheels);
        List<DriveSet.State> gears = new ArrayList<>();
        for (int gear = 0; gear < drivetrain.gears(); gear++) {
            gears.add(state(drive(drivetrain.inGear(gear)), wheels));
        }
        if (!gears.isEmpty()) {
            // com a caixa virada ao contrario a relacao se inverte: a primeira e sempre a mais forte
            gears.sort(Comparator.comparingDouble((DriveSet.State s) -> strength(s)).reversed());
        }
        if (gears.isEmpty() || strength(gears.get(0)) == strength(gears.get(gears.size() - 1))) { // a caixa nao esta no caminho das rodas
            gears.clear();
            gears.add(plain);
        }
        DriveBuilder open = drivetrain.clutches().isEmpty() ? direct : drive(drivetrain.released());
        Set<GridPos> reached = new HashSet<>();
        open.propellers().stream().filter(l -> !l.jammed()).forEach(l -> reached.addAll(l.propellers()));
        Set<Integer> cut = new HashSet<>();
        for (int i = 0; i < propellers.size(); i++) {
            if (!reached.contains(propellers.get(i))) {
                cut.add(i);
            }
        }
        DriveSet.State released = state(open, wheels);
        boolean loosens = !cut.isEmpty() || driven(released) < driven(plain);
        return new DriveSet(gears, loosens ? released : null, cut, drivetrain.lead(), drivetrain.byHand(), !drivetrain.cushions().isEmpty());
    }

    private static DriveSet.State state(DriveBuilder drive, List<GridPos> wheels) {
        return new DriveSet.State(drive.lines(wheels), drive.coasting(wheels));
    }

    private static double strength(DriveSet.State s) {
        return s.lines().stream().mapToDouble(DriveLine::maxForce).sum();
    }

    private static int driven(DriveSet.State s) {
        return s.lines().stream().mapToInt(l -> l.wheels().size()).sum();
    }

    private Set<VehicleState.Warning> faults(List<PropellerLine> lines, boolean looseSurface) {
        Set<GridPos> loose = new HashSet<>();
        blocks.forEach((pos, b) -> {
            if (b.kind() == VehicleBlock.Kind.PROPELLER) {
                loose.add(pos);
            }
        });
        lines.forEach(l -> l.propellers().forEach(loose::remove));
        Set<VehicleState.Warning> out = EnumSet.noneOf(VehicleState.Warning.class);
        if (!loose.isEmpty()) {
            out.add(VehicleState.Warning.LOOSE_PROPELLER);
        }
        if (blocks.values().stream().anyMatch(b -> b.kind() == VehicleBlock.Kind.WHEEL && b.wheel().bare())) {
            out.add(VehicleState.Warning.NO_TRACK);
        }
        if (looseSurface) {
            out.add(VehicleState.Warning.LOOSE_SURFACE);
        }
        if (lines.stream().anyMatch(PropellerLine::jammed)) {
            out.add(VehicleState.Warning.JAMMED);
        }
        return out;
    }

    /** O que o jogador precisa mudar para o veiculo andar bem. */
    public enum Advice {
        NONE,
        /** O ar levanta o nariz cada vez mais: a asa esta na frente do peso. */
        WING_TOO_FAR_FORWARD,
        /** Nada alinha o nariz com o vento. */
        NEEDS_FIN,
        /** Nenhum motor esta ligado as rodas. */
        NO_DRIVE,
        /** Engrenagens que se contradizem. */
        JAMMED,
        /** Nenhuma roda esta ligada ao painel. */
        NO_STEERING,
        /** Ha helice que nenhum motor gira. */
        LOOSE_PROPELLER,
        /** Ha superficie de controle que o painel nao comanda. */
        LOOSE_SURFACE,
        /** Barco sem leme ligado ao painel. */
        NO_RUDDER,
        /** O casco nao desloca agua que baste: pesado demais, ou com um furo. */
        SINKS,
        /** Jato virado para tras ou para o lado. */
        JET_BACKWARDS,
        /** Aviao com o peso atras das rodas de tras ou na frente das da frente: tomba parado. */
        TIPS_OVER,
        /** Submarino com o casco aberto: enche assim que mergulhar. */
        OPEN_HULL,
        /** Submarino que boia mesmo com os tanques cheios. */
        TOO_LIGHT,
        /** Mais peso que as asas aguentam: tire carga ou ponha mais asa. */
        TOO_HEAVY_FOR_WINGS,
        /** Rotor sozinho torce o helicoptero e nada o segura: falta rotor de cauda, ou um segundo rotor girando ao contrario. */
        NO_TAIL_ROTOR,
        /** O peso esta longe do eixo do rotor: inclinar o disco nao basta para segurar o helicoptero nivelado. */
        ROTOR_OFF_CENTER,
        /** Nave que nao se ergue: faltam propulsores para cima. */
        WEAK_LIFT,
        /** Nave sem giroscopio: nao vira nem se equilibra direito. */
        NO_GYRO,
        /** Os propulsores de cima estao longe do meio do peso: a nave tomba. */
        LIFT_OFF_CENTER,
        /** Peso demais para o chassi. */
        WEAK_FRAME,
        /** Peso demais para algum pneu. */
        WEAK_TIRES,
        /** Suspensao sem mola. */
        NO_SPRING,
        /** Peso demais para alguma mola. */
        WEAK_SPRINGS,
        /** Suspensao a ar sem compressor. */
        NO_COMPRESSOR,
        /** Suspensao articulada sem outra na frente ou atras. */
        LONE_BOGIE,
        /** Motor forte demais para uma caixa ou diferencial. */
        WEAK_DRIVE,
        /** Freio fraco demais para o peso. */
        WEAK_BRAKES,
        /** Pecas de esteira sem a esteira. */
        NO_TRACK,
        /** Peso demais para uma esteira. */
        WEAK_TRACK,
        /** As duas esteiras giram presas uma na outra. */
        STIFF_TRACKS,
        /** Esteira sem tensor. */
        LOOSE_TRACK,
        /** Os dois lados de uma articulacao se tocam por outro caminho: ela nao dobra. */
        STUCK_JOINT,
        /** Articulacao sem barra ate o painel. */
        NO_JOINT_CONTROL,
        /** Braco sem eixo do motor. */
        NO_JOINT_POWER,
        /** Braco que nao ergue o proprio peso. */
        HEAVY_ARM,
        /** Cilindro, ou suspensao a oleo, sem mangueira. */
        NO_HOSE,
        /** Circuito de oleo sem bomba girada por um motor. */
        NO_PUMP,
        /** Oleo de menos. */
        LOW_OIL
    }

    private static Advice ground(Vehicle vehicle) {
        VehicleParts parts = vehicle.parts();
        if (parts.faults().contains(VehicleState.Warning.NO_TRACK)) {
            return Advice.NO_TRACK;
        }
        if (parts.lines().isEmpty() && parts.jets().isEmpty() && parts.thrusters().isEmpty()) {
            return Advice.NO_DRIVE;
        }
        if (parts.lines().stream().anyMatch(DriveLine::jammed)) {
            return Advice.JAMMED;
        }
        if (vehicle.bends() || parts.wheels().stream().anyMatch(w -> w.steer() != 0.0)) {
            return Advice.NONE;
        }
        return vehicle.trackSteering() != TrackRow.Steering.NONE ? Advice.NONE : parts.tracks().stream().anyMatch(TrackRow::linked) ? Advice.STIFF_TRACKS : Advice.NO_STEERING;
    }

    /** O que falta numa articulacao; {@code NONE} se nada. @param moving nulo se nenhuma dobra */
    public static Advice joints(Built built, Limbs limbs, Articulation moving) {
        if (built.oil() != null && built.oil().advice() != Advice.NONE) {
            return built.oil().advice();
        }
        if (built.oil() != null && built.oil().loose()) {
            return Advice.NO_HOSE;
        }
        if (limbs == null) {
            return Advice.NONE;
        }
        if (!limbs.stuck().isEmpty()) {
            return Advice.STUCK_JOINT;
        }
        if (!built.reached(limbs, false).containsAll(limbs.joints())) {
            return Advice.NO_JOINT_CONTROL;
        }
        Set<Joint> fed = built.oiled(limbs).keySet();
        if (limbs.joints().stream().anyMatch(j -> j.kind().needsOil() && !fed.contains(j))) {
            return Advice.NO_HOSE;
        }
        Set<Joint> turned = built.reached(limbs, true);
        if (limbs.joints().stream().anyMatch(j -> !j.kind().steered() && !fed.contains(j) && !turned.contains(j))) {
            return Advice.NO_JOINT_POWER;
        }
        return moving != null && moving.load() > 1.0 ? Advice.HEAVY_ARM : Advice.NONE;
    }

    /** Todos os avisos de uma vez, para a oficina; {@link #advice} para no primeiro. @param joints o de {@link #joints} */
    public static List<Advice> problems(Vehicle vehicle, MassProperties mass, BodyDrag drag, Advice joints) {
        Set<Advice> out = new LinkedHashSet<>();
        out.add(joints);
        out.add(advice(vehicle, mass, drag));
        if (vehicle.kind() == VehicleKind.GROUND) {
            out.add(vehicle.frame().ratio() > 1.0 ? Advice.WEAK_FRAME : Advice.NONE);
            out.add(vehicle.tireLoad(mass) <= 1.0 ? Advice.NONE : vehicle.parts().tracks().isEmpty() ? Advice.WEAK_TIRES : Advice.WEAK_TRACK);
            out.add(vehicle.parts().tracks().stream().anyMatch(t -> !t.tense()) ? Advice.LOOSE_TRACK : Advice.NONE);
            out.add(vehicle.suspensionAdvice(mass));
            out.add(vehicle.overload() > OVERLOADED ? Advice.WEAK_DRIVE : Advice.NONE);
            out.add(vehicle.stopping(mass) < WEAK_STOP ? Advice.WEAK_BRAKES : Advice.NONE);
        }
        out.remove(Advice.NONE);
        return List.copyOf(out);
    }

    /** Confere as ligacoes, o peso embaixo do rotor de um helicoptero e o equilibrio de um aviao na velocidade de cruzeiro. */
    public static Advice advice(Vehicle vehicle, MassProperties mass, BodyDrag drag) {
        Set<VehicleState.Warning> faults = vehicle.parts().faults();
        if (faults.contains(VehicleState.Warning.JAMMED)) {
            return Advice.JAMMED;
        }
        if (faults.contains(VehicleState.Warning.LOOSE_PROPELLER)) {
            return Advice.LOOSE_PROPELLER;
        }
        if (faults.contains(VehicleState.Warning.LOOSE_SURFACE)) {
            return Advice.LOOSE_SURFACE;
        }
        if (vehicle.parts().jets().stream().anyMatch(j -> j.axis().dot(vehicle.axes().forward()) < 0.5)) {
            return Advice.JET_BACKWARDS;
        }
        if (vehicle.kind() == VehicleKind.GROUND) {
            Advice links = ground(vehicle);
            return links != Advice.NONE ? links : vehicle.frame().ratio() > 1.0 ? Advice.WEAK_FRAME : vehicle.tireLoad(mass) > 1.0 ? vehicle.parts().tracks().isEmpty() ? Advice.WEAK_TIRES : Advice.WEAK_TRACK : vehicle.parts().tracks().stream().anyMatch(t -> !t.tense()) ? Advice.LOOSE_TRACK : vehicle.suspensionAdvice(mass) != Advice.NONE ? vehicle.suspensionAdvice(mass) : vehicle.overload() > OVERLOADED ? Advice.WEAK_DRIVE : vehicle.stopping(mass) < WEAK_STOP ? Advice.WEAK_BRAKES : Advice.NONE;
        }
        if (vehicle.kind().floats()) {
            if (vehicle.parts().screws().isEmpty()) {
                return Advice.NONE; // sino de mergulho: so sobe e desce
            }
            boolean steers = vehicle.parts().rudders().stream().anyMatch(r -> r.side() != 0.0) || vehicle.parts().wheels().stream().anyMatch(w -> w.steer() != 0.0);
            return steers ? Advice.NONE : Advice.NO_RUDDER;
        }
        if (vehicle.kind() == VehicleKind.CRAFT) {
            Hover hover = new Hover(vehicle.parts().thrusters(), vehicle.parts().gyros(), vehicle.axes());
            return !hover.lifts(mass) ? Advice.WEAK_LIFT : vehicle.parts().gyros() == 0 ? Advice.NO_GYRO : hover.balanced(mass) ? Advice.NONE : Advice.LIFT_OFF_CENTER;
        }
        if (vehicle.kind() == VehicleKind.HELICOPTER) {
            return !vehicle.yawHeld(mass.center(), AirState.SEA_LEVEL_DENSITY) ? Advice.NO_TAIL_ROTOR
                    : vehicle.balanced(mass.center(), AirState.SEA_LEVEL_DENSITY) ? Advice.NONE : Advice.ROTOR_OFF_CENTER;
        }
        if (vehicle.kind() != VehicleKind.AIRPLANE) {
            return Advice.NONE;
        }
        List<LiftingSurface> surfaces = new ArrayList<>(vehicle.parts().wings());
        vehicle.parts().controls().surfaces().forEach(s -> surfaces.add(s.strip().surface()));
        StabilityAnalysis s = StabilityAnalysis.of(new RigidBody(mass, BodyState.atRest(new Vector3d())), drag, surfaces, vehicle.axes().forward(),
                vehicle.axes().up(), CRUISE_SPEED, AirState.SEA_LEVEL_DENSITY);
        if (tips(vehicle, mass)) {
            return Advice.TIPS_OVER;
        }
        if (mass.massKg() > vehicle.maxTakeoffKg()) {
            return Advice.TOO_HEAVY_FOR_WINGS;
        }
        return !s.pitchStable() ? Advice.WING_TOO_FAR_FORWARD : !s.yawStable() ? Advice.NEEDS_FIN : Advice.NONE;
    }

    /** O peso fica fora do apoio das rodas. */
    private static boolean tips(Vehicle vehicle, MassProperties mass) {
        double[] along = vehicle.parts().wheels().stream().mapToDouble(w -> new Vector3d(w.mount()).sub(mass.center()).dot(vehicle.axes().forward())).toArray();
        return along.length > 2 && (Arrays.stream(along).min().orElse(0.0) > -TIP_MARGIN || Arrays.stream(along).max().orElse(0.0) < TIP_MARGIN);
    }

    public static double installedWatts(Map<GridPos, VehicleBlock> blocks) {
        return blocks.values().stream().mapToDouble(VehicleBlock::watts).sum();
    }

    private static Vector3d center(GridPos p) {
        return new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5);
    }

    private static Vector3d vector(Face f) {
        GridPos d = new GridPos(0, 0, 0).relative(f);
        return new Vector3d(d.x(), d.y(), d.z());
    }

    private Face forward() {
        for (Face f : Face.values()) {
            if (vector(f).dot(axes.forward()) > 0.5) {
                return f;
            }
        }
        throw new IllegalStateException();
    }

    // ---------- helices ----------

    /** Empuxa para a frente ou para cima, qualquer que seja o lado do bloco; so a de lado segue o bloco. */
    private Face thrust(VehicleBlock b) {
        Face forward = forward();
        return b.facing().axis() == forward.axis() ? forward : b.facing() == Face.DOWN ? Face.UP : b.facing();
    }

    /** So as helices ligadas a um motor, sem engrenagens travadas no caminho. */
    private List<Engine> engines(List<PropellerLine> lines, List<GridPos> used) {
        SortedMap<GridPos, Double> shares = new TreeMap<>();
        lines.stream().filter(l -> !l.jammed()).forEach(l -> l.propellers().forEach(p -> shares.put(p, l.share())));
        List<Engine> out = new ArrayList<>();
        for (Map.Entry<GridPos, Double> e : shares.entrySet()) {
            VehicleBlock b = blocks.get(e.getKey());
            if (b.propeller().marine()) {
                continue;
            }
            Face push = thrust(b);
            Vector3d axis = vector(push);
            double d = b.propeller().diameterMeters();
            double pitch = Math.abs(axis.dot(axes.forward())) > 0.5 ? CRUISE_PITCH : HOVER_PITCH;
            if (b.propeller() instanceof RotorSpec rotor) {
                // um disco so, girando para um lado: a torcao do motor fica com o veiculo
                double watts = rotor.maxWatts() * e.getValue();
                double thrust = new Propeller(rotorSpec(rotor, pitch, 1.0)).staticThrust(watts, AirState.SEA_LEVEL_DENSITY);
                out.add(new Engine(new RotorMount(new Propeller(rotorSpec(rotor, pitch, INERTIA_PER_THRUST * thrust * d * d)), center(e.getKey()), axis, rotor.reversed()), watts, axes));
                used.add(e.getKey());
                continue;
            }
            double watts = b.propeller().maxWatts() * e.getValue() / HALVES;
            double thrust = new Propeller(spec(d, pitch, 1.0)).staticThrust(watts, AirState.SEA_LEVEL_DENSITY);
            PropellerSpec half = spec(d, pitch, INERTIA_PER_THRUST * thrust * d * d);
            // dois pares de pas em sentidos opostos: um anula a reacao do outro, e a diferenca entre eles vira o veiculo
            for (boolean left : new boolean[] {false, true}) {
                out.add(new Engine(new RotorMount(new Propeller(half), center(e.getKey()), axis, left), watts, axes));
                used.add(e.getKey());
            }
        }
        return out;
    }

    // ---------- barco ----------

    /** Empurram para a frente do veiculo, para qualquer lado que estejam viradas. */
    private List<Screw> screws(List<PropellerLine> lines, List<GridPos> used) {
        List<Screw> out = new ArrayList<>();
        SortedMap<GridPos, Double> shares = new TreeMap<>();
        lines.stream().filter(l -> !l.jammed()).forEach(l -> l.propellers().forEach(p -> shares.put(p, l.share())));
        shares.forEach((pos, share) -> {
            Rotor size = blocks.get(pos).propeller();
            if (size.marine()) {
                out.add(new Screw(center(pos), axes.forward(), size.maxWatts() * share, size.diameterMeters()));
                used.add(pos);
            }
        });
        return out;
    }

    private List<Rudder> rudders(Set<GridPos> linked) {
        List<Rudder> out = new ArrayList<>();
        blocks.forEach((pos, b) -> {
            if (b.kind() == VehicleBlock.Kind.RUDDER) {
                boolean stern = center(pos).sub(mass.center()).dot(axes.forward()) < 0.0;
                out.add(new Rudder(center(pos), !linked.contains(pos) ? 0.0 : stern ? 1.0 : -1.0));
            }
        });
        return out;
    }

    private List<Jet> jets() {
        return blocks.entrySet().stream().filter(e -> e.getValue().spec() instanceof EngineSize size && size.jet())
                .map(e -> new Jet(center(e.getKey()), vector(e.getValue().facing()), (EngineSize) e.getValue().spec())).toList();
    }

    private List<Thruster> thrusters() {
        return blocks.entrySet().stream().filter(e -> e.getValue().spec() instanceof EngineSize size && size.plasma())
                .map(e -> new Thruster(center(e.getKey()), vector(e.getValue().facing()), (EngineSize) e.getValue().spec())).toList();
    }

    private List<Vector3dc> ballast() {
        return blocks.entrySet().stream().filter(e -> e.getValue().kind() == VehicleBlock.Kind.BALLAST).<Vector3dc>map(e -> center(e.getKey())).toList();
    }

    /** Rotor de pas avulsas: o numero e a largura delas sao as de verdade. */
    private static PropellerSpec rotorSpec(RotorSpec r, double pitch, double inertia) {
        double d = r.diameterMeters();
        return new PropellerSpec(d, pitch * d, r.blades(), r.blade().chordRatio() * d, inertia, MAX_RPM);
    }

    private static PropellerSpec spec(double diameter, double pitch, double inertia) {
        return new PropellerSpec(diameter, pitch * diameter, BLADES, CHORD * diameter, inertia, MAX_RPM);
    }

    // ---------- asas ----------

    /** Asa deitada la atras e estabilizador: nao tem curvatura, senao levantaria a cauda e afundaria o nariz. */
    private LiftingSurface tailplane(LiftingSurface s) {
        double tail = blocks.keySet().stream().mapToDouble(p -> mass.center().dot(axes.forward()) - center(p).dot(axes.forward())).max().orElse(0.0);
        double behind = mass.center().dot(axes.forward()) - s.position().dot(axes.forward());
        return behind > Math.max(TAIL_FROM, 0.5 * tail) && s.airfoil().zeroLiftAngleRad() != 0.0 ? s.withAirfoil(Airfoil.flat(s.airfoil().aspectRatio())) : s;
    }

    /** Blocos de asa estragados. */
    private Set<GridPos> torn() {
        Set<GridPos> out = new HashSet<>();
        blocks.forEach((pos, b) -> {
            if (b.torn()) {
                out.add(pos);
            }
        });
        return out;
    }

    /** Guarda de que blocos e cada faixa de asa, na ordem de {@link VehicleParts#wings}. */
    private void remember(WingStrip s) {
        wingCells.add(s.cells());
    }

    private Map<GridPos, WingBlock> wingsOf(VehicleBlock.Kind kind) {
        Face forward = forward();
        Face side = null;
        for (Face f : Face.values()) {
            side = vector(f).dot(axes.right()) > 0.5 ? f : side;
        }
        // a deriva e simetrica; so a asa deitada tem perfil curvo, e a superficie movel nunca
        WingBlock flat = new WingBlock(Face.UP, forward, kind == VehicleBlock.Kind.WING);
        WingBlock fin = new WingBlock(side, forward, false);
        Map<GridPos, WingBlock> out = new HashMap<>();
        blocks.forEach((pos, b) -> {
            if (b.kind() == kind) {
                out.put(pos, b.upright() ? fin : b.tilt() == 0.0 || b.facing() == null ? flat : new WingBlock(Face.UP, forward, flat.cambered(), roll(b)));
            }
        });
        return out;
    }

    /** Inclinacao da asa em torno da frente do veiculo, pela regra da mao direita: o bloco a mede em torno do proprio bordo de ataque. */
    private double roll(VehicleBlock b) {
        Vector3d up = new Vector3d(0, 1, 0);
        Vector3d right = vector(b.facing()).cross(up, new Vector3d());
        Vector3d normal = new Vector3d(up).mul(Math.cos(b.tilt())).fma(Math.sin(b.tilt()), right);
        Vector3d f = new Vector3d(axes.forward());
        double angle = Math.atan2(up.cross(normal, new Vector3d()).dot(f), up.dot(normal));
        return Math.clamp(angle, -WingBlock.MAX_ROLL, WingBlock.MAX_ROLL);
    }

    /** Nulo se nao ha superficies moveis; vazio se nenhuma esta ligada: continua sendo um aviao, so que sem comando. */
    private FlightControls controls(Map<GridPos, WingBlock> movable, Set<GridPos> loose, Map<GridPos, Integer> surfaceOf) {
        if (movable.isEmpty()) {
            return null;
        }
        Map<GridPos, WingBlock> found = new HashMap<>(movable);
        found.keySet().removeAll(loose);
        List<ControlSurface> out = WingBuilder.build(found, solid, torn()).stream()
                .map(s -> new ControlSurface(s, FLAP, MAX_DEFLECTION, DEFLECTION_RATE, HINGE_TORQUE)).toList();
        found.forEach((pos, wing) -> {
            Vector3d up = vector(wing.up());
            double nearest = Double.POSITIVE_INFINITY;
            for (int i = 0; i < out.size(); i++) {
                LiftingSurface s = out.get(i).strip().surface();
                double d = s.up().dot(up) > 0.5 ? center(pos).distance(new Vector3d(s.position())) : Double.POSITIVE_INFINITY;
                if (d < nearest) {
                    nearest = d;
                    surfaceOf.put(pos, i);
                }
            }
        });
        return new FlightControls(out, null);
    }

    // ---------- rodas ----------

    /**
     * O veiculo vira em torno das rodas que nao viram, ou do meio se todas viram. Cada roda ligada ao painel vira conforme a distancia
     * ate ali: num caminhao de varios eixos o da ponta vira tudo, os seguintes menos, e os de tras desse ponto, ao contrario.
     */
    private GridPos next(GridPos pos, Vector3dc way) {
        return new GridPos(pos.x() + (int) Math.round(way.x()), pos.y() + (int) Math.round(way.y()), pos.z() + (int) Math.round(way.z()));
    }

    private boolean sameTrack(GridPos a, GridPos b) {
        VehicleBlock one = blocks.get(a);
        VehicleBlock other = blocks.get(b);
        return one != null && other != null && one.kind() == VehicleBlock.Kind.WHEEL && other.kind() == VehicleBlock.Kind.WHEEL && one.wheel().tire().track()
                && one.wheel().tire() == other.wheel().tire() && one.facing() == other.facing();
    }

    private static Set<GridPos> union(Set<GridPos> a, Set<GridPos> b) {
        Set<GridPos> out = new HashSet<>(a);
        out.addAll(b);
        return out;
    }

    /** Junta as pecas de esteira que estao em fila. @param linked rodas que uma barra toca @param crossed o que gira com um diferencial para esteiras comandado */
    private List<TrackRow> tracks(List<GridPos> wheels, Set<GridPos> linked, Set<GridPos> crossed) {
        List<TrackRow> out = new ArrayList<>();
        Vector3d back = new Vector3d(axes.forward()).negate();
        for (GridPos start : wheels) {
            if (!blocks.get(start).wheel().tire().track() || sameTrack(start, next(start, back))) {
                continue;
            }
            List<GridPos> row = new ArrayList<>(List.of(start));
            while (sameTrack(start, next(row.get(row.size() - 1), axes.forward()))) {
                row.add(next(row.get(row.size() - 1), axes.forward()));
            }
            if (row.size() > 1) {
                List<TrackRole> roles = row.stream().map(p -> blocks.get(p).wheel().role()).toList();
                boolean ends = roles.get(0).end() && roles.get(roles.size() - 1).end();
                out.add(new TrackRow(row.stream().map(wheels::indexOf).toList(), ends && roles.contains(TrackRole.TENSIONER), TrackRow.carried(row.size(), roles.stream().filter(r -> r == TrackRole.CARRIER).count()),
                        row.stream().anyMatch(p -> linked.contains(p) || crossed.contains(p)), center(start).dot(axes.right())));
            }
        }
        return out;
    }

    /** Encostada numa estrutura de sustentacao. */
    private boolean braced(GridPos pos) {
        return Stream.of(axes.right(), axes.right().negate()).map(s -> blocks.get(next(pos, s))).anyMatch(b -> b != null && b.kind() == VehicleBlock.Kind.TRACK_FRAME);
    }

    private List<Wheel> wheels(List<GridPos> found, Set<GridPos> linked, Set<GridPos> geared, Set<GridPos> tied) {
        double[] along = found.stream().mapToDouble(p -> center(p).dot(axes.forward())).toArray();
        double[] fixed = found.stream().filter(p -> !linked.contains(p) || blocks.get(p).wheel().role() != null).mapToDouble(p -> center(p).dot(axes.forward())).toArray();
        double pivot = Arrays.stream(fixed).average().orElseGet(() -> (Arrays.stream(along).max().orElse(0.0) + Arrays.stream(along).min().orElse(0.0)) / 2.0);
        double longest = found.stream().filter(linked::contains).filter(p -> blocks.get(p).wheel().role() == null).mapToDouble(p -> Math.abs(center(p).dot(axes.forward()) - pivot)).max().orElse(0.0);
        List<Wheel> out = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            GridPos pos = found.get(i);
            double steer = !linked.contains(pos) || blocks.get(pos).wheel().role() != null ? 0.0 : longest < SAME_AXLE ? 1.0 : (along[i] - pivot) / longest;
            Rig rig = blocks.get(pos).wheel().rig();
            steer *= rig == null ? 1.0 : rig.kind().steer();
            out.add(Wheel.of(blocks.get(pos).wheel(), center(pos).fma(0.5, axes.up()), steer).linked(geared.contains(pos), tied.contains(pos)).braced(blocks.get(pos).wheel().role() != null && braced(pos) ? BRACED : 1.0));
        }
        return out;
    }

    // ---------- envelopes ----------

    /** Nulo se nenhum envelope segura gas. */
    private Aerostat aerostat(double gasKg) {
        Set<GridPos> airtight = new HashSet<>();
        blocks.forEach((pos, b) -> {
            if (b.kind() == VehicleBlock.Kind.ENVELOPE) {
                airtight.add(pos);
            }
        });
        Set<GridPos> porous = new HashSet<>(solid);
        porous.removeAll(airtight);
        List<Compartment> spaces = EnvelopeFinder.find(airtight, porous, Face.UP);
        if (spaces.isEmpty()) {
            return null;
        }
        Atmosphere sea = Atmosphere.still(0.0, 1.0);
        double volume = spaces.stream().mapToDouble(Compartment::volume).sum();
        double wanted = Math.min(gasKg, mass.massKg() / (Atmosphere.AIR_MOLAR_MASS / HYDROGEN.molarMass() - 1.0));
        List<GasCell> cells = new ArrayList<>();
        for (Compartment space : spaces) {
            GasCell cell = new GasCell(space, EnvelopeSpec.CANVAS, HYDROGEN, 0.0, sea.kelvin());
            cell.fill(wanted * space.volume() / volume, sea.kelvin(), sea);
            cells.add(cell);
        }
        return new Aerostat(mass, cells);
    }
}
