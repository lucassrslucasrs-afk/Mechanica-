package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.Corner;
import com.mechanica.automation.actuator.GearboxKind;
import com.mechanica.mechanical.grid.Differential;
import com.mechanica.mechanical.grid.DriveTrace;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.Terrain;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.hand.HandGrip;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Veiculos feitos so de blocos que o jogador tem, com as massas do jogo. A frente e o norte (-Z). */
class VehicleBuilderTest {
    private static final double DT = 0.05;
    private static final TerrainView FLAT = new TerrainView() {
        @Override
        public boolean isLoaded(GridPos pos) {
            return true;
        }

        @Override
        public CellShape shape(GridPos pos) {
            return pos.y() < 0 ? CellShape.FULL : CellShape.EMPTY;
        }
    };

    static final class Craft {
        final TreeMap<GridPos, VehicleBlock> blocks = new TreeMap<>();
        final Map<GridPos, DriveTrace.Node> nodes = new HashMap<>();
        final Map<GridPos, Face> clutches = new HashMap<>();
        final Map<GridPos, Face> gearboxes = new HashMap<>();
        final Set<GridPos> heavy = new HashSet<>();
        final Map<GridPos, Double> masses = new HashMap<>();
        final Map<GridPos, CellShape> cells = new HashMap<>();
        VehicleBuilder.Built built;
        Vehicle vehicle;
        RigidBody body;
        CollisionWorld world;
        final Set<GridPos> sloped = new HashSet<>();
        BodyDrag drag;
        MassProperties mass;
        int id;
        TerrainView terrain = FLAT;

        Craft plain(double kg, int x, int y, int z) {
            GridPos p = new GridPos(x, y, z);
            masses.put(p, kg);
            cells.put(p, CellShape.FULL);
            return this;
        }

        Craft remove(int x, int y, int z) {
            masses.remove(new GridPos(x, y, z));
            cells.remove(new GridPos(x, y, z));
            return this;
        }

        /** Carroceria inclinada: o vento escorrega. */
        Craft slope(int x, int y, int z) {
            sloped.add(new GridPos(x, y, z));
            return plain(10, x, y, z);
        }

        Craft frame(int x, int y, int z) {
            return plain(25, x, y, z);
        }

        Craft put(VehicleBlock b, double kg, int x, int y, int z) {
            plain(kg, x, y, z);
            blocks.put(new GridPos(x, y, z), b);
            if (b.kind() == Kind.WHEEL) {
                cells.put(new GridPos(x, y, z), CellShape.partial(List.of(new CellBox(0, 0.5, 0, 1, 1, 1)), Surface.DEFAULT));
            }
            return this;
        }

        Craft engine(int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), shaft(Face.EAST, Face.WEST)); // atravessado: uma ponta para cada lado
            return put(VehicleBlock.of(Kind.ENGINE), 150, x, y, z);
        }

        /** Uma ponta para a frente e outra para tras. */
        Craft engineAlong(int x, int y, int z) {
            engine(x, y, z);
            return ends(Face.NORTH, Face.SOUTH, x, y, z);
        }

        Craft joint(Face a, Face b, int x, int y, int z) {
            plain(25, x, y, z);
            nodes.put(new GridPos(x, y, z), DriveTrace.Node.of(Map.of(a, Transmission.DIRECT, b, Corner.between(a, b))));
            return this;
        }

        Craft ends(Face a, Face b, int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), shaft(a, b));
            return this;
        }

        /** Trem de pouso: o bloco fica um acima do chao. */
        Craft gear(int x, int y, int z) {
            put(VehicleBlock.wheel(new WheelSpec(Tire.PLAIN_SMALL, Suspension.NORMAL, true)), 60, x, y, z);
            return this;
        }

        Craft rod(int x, int y, int z) {
            return put(VehicleBlock.of(Kind.STEERING_ROD), 8, x, y, z);
        }

        Craft shaft(int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), shaft(Face.EAST, Face.WEST));
            return plain(20, x, y, z);
        }

        Craft cog(Cog.Size size, int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), new DriveTrace.Node(shaft(Face.EAST, Face.WEST).ends(), new Cog(Axis.X, size), null, 1.0, null));
            return plain(20, x, y, z);
        }

        private static DriveTrace.Node shaft(Face a, Face b) {
            return DriveTrace.Node.of(Map.of(a, Transmission.DIRECT, b, Transmission.DIRECT));
        }

        /** Troca as rodas, e as pecas na altura delas ficam finas como as do jogo. */
        Craft wheels(WheelSpec spec) {
            blocks.replaceAll((p, b) -> b.kind() == Kind.WHEEL ? VehicleBlock.wheel(spec) : b);
            blocks.forEach((p, b) -> {
                if (b.kind() == Kind.WHEEL) {
                    masses.put(p, spec.tire().massKg());
                    cells.put(p, CellShape.partial(List.of(new CellBox(0, spec.tire().diameter() == 1 ? 0.5 : 0.75, 0, 1, 1, 1)), Surface.DEFAULT));
                } else if (p.y() == 0) {
                    cells.put(p, CellShape.partial(List.of(new CellBox(0, 0.375, 0.375, 1, 0.625, 0.625)), Surface.DEFAULT));
                }
            });
            return this;
        }

        Craft wheel(int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), DriveTrace.Node.of(Map.of(x > 0 ? Face.WEST : Face.EAST, Transmission.DIRECT)));
            return put(VehicleBlock.of(Kind.WHEEL), 25, x, y, z);
        }

        Craft rotor(Face f, RotorSpec r, int x, int y, int z) {
            ends(f, f.opposite(), x, y, z);
            return put(VehicleBlock.rotor(f, r), r.massKg(), x, y, z);
        }

        Craft propeller(Face f, PropellerSize s, int x, int y, int z) {
            ends(f, f.opposite(), x, y, z);
            return put(VehicleBlock.propeller(f, s), s.massKg(), x, y, z);
        }

        Craft wing(Kind k, boolean upright, int x, int y, int z) {
            return put(VehicleBlock.wing(k, upright), 12, x, y, z);
        }

        /** Asa inclinada, com o bordo de ataque para o norte. */
        Craft tilted(Kind k, double tilt, int x, int y, int z) {
            return put(VehicleBlock.wing(k, Face.NORTH, tilt), 12, x, y, z);
        }

        Craft ready(GridPos seat, double gas) {
            MassProperties.Accumulator sum = new MassProperties.Accumulator();
            masses.forEach((p, kg) -> sum.addBlock(kg, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
            mass = sum.build();
            var axes = new Cabin(List.of(new Seat(seat, Face.NORTH)), 0).axes();
            built = VehicleBuilder.build(blocks, drivetrain(), cells.keySet(), mass, axes, gas);
            vehicle = new Vehicle(built.parts(), axes);
            int low = cells.keySet().stream().mapToInt(GridPos::y).min().orElseThrow();
            body = new RigidBody(mass, new BodyState(new Vector3d(mass.center()).sub(0, low, 0), new Quaterniond(), new Vector3d(), new Vector3d()));
            Set<GridPos> windy = new HashSet<>(cells.keySet());
            blocks.forEach((p, b) -> {
                if (b.kind().hasOwnDrag()) {
                    windy.remove(p);
                }
            });
            drag = new BodyDrag(windy, sloped);
            world = new CollisionWorld(terrain);
            limbs = Limbs.find(cells.keySet(), blocks, seat, axes);
            boolean bends = limbs != null && limbs.size() > 1;
            id = world.add(body, bends ? shape(limbs.cells(0)) : new BodyShape(cells));
            if (bends) {
                List<BodyShape> shapes = new java.util.ArrayList<>();
                List<MassProperties> parts = new java.util.ArrayList<>();
                for (int i = 0; i < limbs.size(); i++) {
                    shapes.add(shape(limbs.cells(i)));
                    MassProperties.Accumulator part = new MassProperties.Accumulator();
                    limbs.cells(i).forEach(p -> part.addBlock(masses.get(p), p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
                    parts.add(part.build());
                }
                arms = new Articulation(limbs, body, world, id, parts, shapes, built.reached(limbs, false), built.reached(limbs, true), built.oil(), built.oiled(limbs));
                List<GridPos> wheels = blocks.keySet().stream().filter(p -> blocks.get(p).kind() == Kind.WHEEL).toList();
                vehicle.setLimbs(limbs, wheels.stream().mapToInt(limbs::limbOf).toArray(), limbs.joints().stream().anyMatch(j -> j.kind().steered()));
            }
            vehicle.setOil(built.oil());
            vehicle.setRunning(true);
            return this;
        }

        private BodyShape shape(Set<GridPos> some) {
            Map<GridPos, CellShape> out = new HashMap<>(cells);
            out.keySet().retainAll(some);
            return new BodyShape(out);
        }

        Limbs limbs;
        Articulation arms;
        int armKeys;

        Craft bend(JointKind kind, boolean rolled, Face facing, int x, int y, int z) {
            if (kind.passes()) {
                ends(facing, facing.opposite(), x, y, z);
            } else {
                nodes.put(new GridPos(x, y, z), DriveTrace.Node.of(Map.of(facing.opposite(), Transmission.DIRECT)));
            }
            return put(VehicleBlock.joint(new JointSpec(kind, rolled, 0), facing), kind.massKg(), x, y, z);
        }

        /** Peca de oleo; o reservatorio vai cheio. */
        Craft oil(HydraulicPart part, int x, int y, int z) {
            return oil(new HydraulicSpec(part, 1.0, part == HydraulicPart.RESERVOIR ? 100.0 : 0.0, 0.0), x, y, z);
        }

        Craft oil(HydraulicSpec spec, int x, int y, int z) {
            return put(VehicleBlock.hydraulic(spec), spec.part().massKg(), x, y, z);
        }

        /** Bomba ou motor hidraulico, com a ponta de eixo para este lado. */
        Craft oil(HydraulicPart part, Face end, int x, int y, int z) {
            nodes.put(new GridPos(x, y, z), DriveTrace.Node.of(Map.of(end, Transmission.DIRECT)));
            return oil(part, x, y, z);
        }

        final Map<GridPos, GearboxKind> kinds = new HashMap<>();
        final Map<GridPos, Drivetrain.Divider> dividers = new HashMap<>();
        final Map<GridPos, Double> limits = new HashMap<>();

        private Drivetrain drivetrain() {
            if (kinds.isEmpty() && dividers.isEmpty() && limits.isEmpty()) {
                return new Drivetrain(nodes, clutches, gearboxes, heavy);
            }
            return new Drivetrain(nodes, clutches, gearboxes, kinds, dividers, limits, Set.of());
        }

        /** Entre duas rodas: a linha passa de frente para tras. Entre dois eixos: a linha entra por cima. */
        Craft divider(Differential kind, double share, int x, int y, int z) {
            GridPos p = new GridPos(x, y, z);
            Transmission out = new Transmission(kind.ratio(), kind.efficiency(), true);
            Face left = kind.axle() ? Face.EAST : Face.NORTH;
            Face in = kind.axle() ? Face.NORTH : Face.UP;
            Map<Face, Transmission> ends = new HashMap<>(Map.of(in, Transmission.DIRECT, left, out, left.opposite(), out));
            if (kind.axle()) {
                ends.put(Face.SOUTH, Transmission.DIRECT);
            }
            nodes.put(p, DriveTrace.Node.of(ends));
            dividers.put(p, new Drivetrain.Divider(kind, left, left.opposite(), share));
            limits.put(p, kind.inputNm());
            return plain(kind.massKg(), x, y, z);
        }

        com.mechanica.physics.buoyancy.Hull hull;

        void run(int forward, int side, int vertical, double seconds) {
            run(forward, side, vertical, seconds, VehicleBuilder.installedWatts(blocks));
        }

        void run(int forward, int side, int vertical, double seconds, double watts) {
            for (int i = 0; i < seconds / DT; i++) {
                AirState air = AirState.still(body.position().y(), 1);
                PilotKeys keys = new PilotKeys(forward, side, vertical, armKeys);
                if (arms != null) {
                    double spent = arms.tick(keys, vehicle.steering(), vehicle.running(), watts, DT);
                    vehicle.setArms(spent, arms.overloaded(), arms.blocked());
                    vehicle.pose();
                }
                vehicle.tick(body, keys, watts, air, 0, terrain, DT);
                drag.apply(body, air);
                if (hull != null) {
                    vehicle.setAround(new Ballast.Water(hull.lift(), hull.middle(), hull.submerged()));
                    hull.tick(body, terrain, 100, DT);
                }
                world.wake(id);
                world.step(DT);
            }
        }

        double speed() {
            return body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(vehicle.axes().forward());
        }
    }

    /** Fuselagem de armacao com cabine: 5 de comprimento. */
    private static Craft cabin() {
        Craft c = new Craft();
        for (int z = 0; z < 4; z++) {
            c.frame(0, 1, z);
        }
        return c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1);
    }

    @Test
    void carOfBlocksDrivesAndSteers() {
        Craft c = cabin().engine(0, 1, 3).rod(0, 1, 0); // motor entre as rodas de tras, barra entre as da frente
        for (int x : new int[] {-1, 1}) {
            c.wheel(x, 1, 0).wheel(x, 1, 3);
        }
        c.ready(new GridPos(0, 2, 1), 0);
        assertEquals(VehicleKind.GROUND, c.vehicle.kind());
        c.run(0, 0, 0, 3);
        assertEquals(0.1, c.body.position().y() - c.mass.center().y() + 1, 0.05, "folga embaixo da roda"); // o bloco mais baixo esta em y = 1
        c.run(1, 0, 0, 6);
        assertTrue(c.speed() > 8, "" + c.speed());
        assertTrue(c.vehicle.grounded());
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 2);
        assertTrue(Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360) > 10);
        c.run(0, 0, 1, 6);
        assertTrue(c.body.velocity().length() < 0.2, "" + c.body.velocity());
    }

    /** Volante todo virado, acelerando sempre: alto e estreito, mas nao capota. */
    @Test
    void carDoesNotRollOverInATurn() {
        Craft c = cabin().engine(0, 0, 3).rod(0, 0, 0).rod(0, 1, 0);
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {0, 3}) {
                c.wheel(x, 0, z).frame(x, 1, z);
            }
        }
        c.ready(new GridPos(0, 2, 1), 0);
        c.run(1, 0, 0, 5);
        c.run(1, 1, 0, 6);
        c.run(1, -1, 0, 6);
        assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 25, "" + c.vehicle.instruments().rollDegrees());
        assertTrue(c.speed() > 5, "" + c.speed());
    }

    /** Quatro rodas, com o que for posto entre elas. */
    private static Craft chassis() {
        Craft c = cabin();
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {0, 3}) {
                c.wheel(x, 0, z).frame(x, 1, z);
            }
        }
        return c;
    }

    private static Craft finished(Craft c) {
        return c.ready(new GridPos(0, 2, 1), 0);
    }

    private static VehicleBuilder.Advice advice(Craft c) {
        return VehicleBuilder.advice(c.vehicle, c.mass, c.drag);
    }

    @Test
    void nothingTurnsWithoutShafts() {
        Craft c = finished(chassis().engine(0, 2, 3).rod(0, 0, 0).rod(0, 1, 0));
        assertEquals(VehicleBuilder.Advice.NO_DRIVE, advice(c));
        c.run(1, 0, 0, 5);
        assertTrue(Math.abs(c.speed()) < 0.1, "" + c.speed());
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.NO_DRIVE));
    }

    /** Anda, mas nao faz curva. */
    @Test
    void withoutRodsTheWheelDoesNothing() {
        Craft c = finished(chassis().engine(0, 0, 3).rod(0, 1, 0)); // a barra nao chega as rodas
        assertEquals(VehicleBuilder.Advice.NO_STEERING, advice(c));
        c.run(1, 0, 0, 3);
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 3);
        assertTrue(c.speed() > 5, "" + c.speed());
        assertEquals(0, Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360), 0.5);
        Craft one = finished(chassis().engine(0, 0, 3).rod(0, 0, 0).rod(0, 1, 0));
        assertEquals(VehicleBuilder.Advice.NONE, advice(one));
        List<Double> steer = one.built.parts().wheels().stream().map(Wheel::steer).sorted().toList();
        assertEquals(List.of(0.0, 0.0, 1.0, 1.0), steer);
    }

    /** Motor de um lado so: o carro inclina um pouco, mas nao puxa para aquele lado. */
    @Test
    void anUnevenCarStillGoesStraight() {
        Craft c = finished(chassis().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).engine(1, 1, 3).rod(0, 0, 0).rod(0, 1, 0));
        c.run(0, 0, 0, 2);
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 0, 0, 6);
        assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) > 0.5, "" + c.vehicle.instruments().rollDegrees());
        assertTrue(c.speed() > 10, "" + c.speed());
        assertEquals(0, Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360), 3);
    }

    /** Barra ate as rodas de tras: elas viram ao contrario, e o carro vira mais fechado. */
    @Test
    void rearWheelsSteerTheOtherWay() {
        Craft c = finished(chassis().rod(0, 0, 0).rod(0, 1, 0).rod(0, 1, 1).rod(0, 1, 2).rod(0, 1, 3).rod(0, 0, 3).engine(0, 2, 3));
        c.built.parts().wheels().forEach(w -> assertEquals(w.mount().z() < 2 ? 1.0 : -1.0, w.steer()));
    }

    /** Pequena no motor e grande na roda: o dobro da forca, menos a perda dos dentes, e metade da velocidade. */
    @Test
    void gearsTradeSpeedForForce() {
        Craft fast = finished(chassis().engine(0, 0, 3).rod(0, 0, 0).rod(0, 1, 0));
        Craft strong = chassis().cog(Cog.Size.LARGE, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 2).engine(1, 1, 2).rod(0, 0, 0).rod(0, 1, 0);
        strong.plain(20_000, 0, 1, 1);
        finished(strong);
        DriveLine one = fast.built.parts().lines().get(0);
        DriveLine two = strong.built.parts().lines().get(0);
        assertEquals(2.0 * Cog.EFFICIENCY, two.maxForce() / one.maxForce(), 1.0e-9);
        assertEquals(0.5, two.maxSpeed() / one.maxSpeed(), 1.0e-9);
        assertEquals(2, two.wheels().size());
        assertFalse(two.jammed());
        // o eixo do motor gira ao contrario do da roda, e o dobro
        assertEquals(-2.0, two.turns().get(new GridPos(1, 1, 2)) / two.turns().get(new GridPos(1, 0, 3)), 1.0e-9);
        strong.run(1, 0, 0, 4);
        assertTrue(strong.speed() > 2, "" + strong.speed());
        fast.run(1, 0, 0, 25);
        assertTrue(fast.speed() > 20 && fast.speed() <= one.maxSpeed() + 0.1, "" + fast.speed());
        fast.run(-1, 0, 0, 25);
        assertTrue(fast.speed() < -5, "re: " + fast.speed());
    }

    /** Motor, uma peca comandada e um par de engrenagens ate as rodas de tras. */
    private static Craft commanded(boolean gearbox, double load) {
        Craft c = chassis().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).shaft(1, 1, 3).engine(2, 1, 3).rod(0, 0, 0).rod(0, 1, 0);
        (gearbox ? c.gearboxes : c.clutches).put(new GridPos(1, 1, 3), Face.WEST);
        return finished(c.plain(load, 0, 1, 1).plain(200, -2, 1, 3)); // e um contrapeso para o motor
    }

    @Test
    void lowGearsPullAndHighGearsRun() {
        Craft c = commanded(true, 25);
        List<DriveSet.State> gears = c.built.parts().drive().gears();
        assertEquals(Drivetrain.RATIOS.size(), gears.size());
        for (int i = 1; i < gears.size(); i++) {
            DriveLine low = gears.get(i - 1).lines().get(0);
            DriveLine high = gears.get(i).lines().get(0);
            assertTrue(low.maxForce() > high.maxForce() && low.maxSpeed() < high.maxSpeed());
        }
        c.vehicle.shift(1);
        c.vehicle.shift(-1); // manual, na primeira
        c.run(1, 0, 0, 15);
        double first = c.speed();
        assertTrue(first > 8 && first <= gears.get(0).lines().get(0).maxSpeed() + 0.1, "" + first);
        assertEquals(new GearReading(1, false, false), c.vehicle.instruments().gears());
        c.vehicle.shift(1);
        c.vehicle.shift(1);
        c.run(1, 0, 0, 25);
        assertTrue(c.speed() > 1.5 * first, c.speed() + " de " + first);
        for (int i = 0; i < 9; i++) {
            c.vehicle.shift(-1);
        }
        assertTrue(new Gearbox(c.built.parts().drive()).reading().automatic());
        c.run(0, 0, 0, 0.1);
        assertTrue(c.vehicle.instruments().gears().automatic());
    }

    /** A caixa pesada tem sete marchas; a primeira empurra quase o dobro, e a ultima corre mais. */
    @Test
    void theHeavyGearboxGoesFurther() {
        Craft light = commanded(true, 25);
        Craft heavy = chassis().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).shaft(1, 1, 3).engine(2, 1, 3).rod(0, 0, 0).rod(0, 1, 0);
        heavy.gearboxes.put(new GridPos(1, 1, 3), Face.WEST);
        heavy.heavy.add(new GridPos(1, 1, 3));
        finished(heavy.plain(25, 0, 1, 1).plain(200, -2, 1, 3));
        List<DriveSet.State> few = light.built.parts().drive().gears();
        List<DriveSet.State> many = heavy.built.parts().drive().gears();
        assertEquals(7, many.size());
        assertTrue(many.get(0).lines().get(0).maxForce() > 1.8 * few.get(0).lines().get(0).maxForce());
        assertTrue(many.get(6).lines().get(0).maxSpeed() > few.get(4).lines().get(0).maxSpeed());
        for (int i = 0; i < 9; i++) {
            heavy.vehicle.shift(1);
        }
        heavy.run(1, 0, 0, 1);
        assertEquals(new GearReading(7, false, false), heavy.vehicle.instruments().gears());
    }

    /** Caminhao do tamanho maximo, 64 blocos, com seis eixos e 30 toneladas: anda, faz curva e para sem virar. */
    @Test
    void theLongestTruckDrives() {
        Craft c = longTruck(3);
        assertEquals(VehicleBuilder.Advice.NONE, advice(c));
        List<Double> steer = c.built.parts().wheels().stream().map(Wheel::steer).distinct().sorted().toList();
        assertEquals(5, steer.size());
        assertEquals(0.0, steer.get(0), 0.0);
        assertEquals(1.0, steer.get(4), 1e-9);
        assertEquals(18.0 / 54.0, steer.get(1), 1e-9);
        c.run(1, 0, 0, 20);
        assertTrue(c.speed() > 8, "" + c.speed());
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 8);
        double turned = Math.abs(Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360));
        assertTrue(turned > 8 && Math.abs(c.vehicle.instruments().rollDegrees()) < 10, turned + ", " + c.vehicle.instruments().rollDegrees());
        c.run(0, 0, 1, 12);
        assertTrue(c.body.velocity().length() < 0.2, "" + c.body.velocity());
    }

    /** @param high camadas de carga; a 11 ele chega a uns 2048 blocos */
    static Craft longTruck(int high) {
        Craft c = new Craft();
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).rod(0, 1, 0);
        for (int x = -1; x <= 1; x++) {
            for (int z : new int[] {0, 12, 24, 36}) {
                c.rod(x, 0, z);
            }
            for (int z = 0; z < 64; z++) {
                if (x == 0 && z <= 36) { // as barras seguem por dentro do chassi ate o quarto eixo
                    c.rod(x, 1, z);
                } else {
                    c.frame(x, 1, z);
                }
                for (int y = 2; y < 2 + high && z > 3; y++) {
                    c.plain(30_000.0 / (3 * 60 * high), x, y, z);
                }
            }
        }
        for (int z : new int[] {0, 12, 24, 36, 48, 60}) {
            for (int x : new int[] {-2, 2}) {
                c.wheel(x, 0, z);
            }
            if (z >= 48) { // dois eixos de tras com motor
                for (int x = -1; x <= 1; x++) {
                    c.engine(x, 0, z);
                }
            }
        }
        return c.ready(new GridPos(0, 2, 1), 0);
    }

    /** Um caminhao pesado arranca bem melhor com marchas do que com o motor ligado direto, e chega a mesma velocidade. */
    @Test
    void theAutomaticFindsTheGear() {
        Craft auto = commanded(true, 25_000);
        Craft direct = commanded(false, 25_000);
        Set<Integer> used = new HashSet<>();
        double early = 0;
        for (int i = 0; i < 240; i++) {
            auto.run(1, 0, 0, 0.5);
            direct.run(1, 0, 0, 0.5);
            used.add(auto.vehicle.instruments().gears().gear());
            early = i == 12 ? auto.speed() / direct.speed() : early;
        }
        assertTrue(early > 1.2, "" + early);
        assertTrue(used.size() >= 3, "" + used);
        assertTrue(auto.speed() > 0.95 * direct.speed(), auto.speed() + " contra " + direct.speed());
        assertTrue(auto.vehicle.instruments().warnings().isEmpty(), "" + auto.vehicle.instruments().warnings());
    }

    @Test
    void theClutchLetsTheCarRoll() {
        Craft c = commanded(false, 25);
        assertEquals(1, c.built.parts().drive().gears().size());
        c.run(1, 0, 0, 6);
        double fast = c.speed();
        c.vehicle.toggleClutch();
        c.run(1, 0, 0, 3); // acelerando a toa
        assertTrue(c.speed() < fast && c.speed() > 0.5 * fast, c.speed() + " de " + fast);
        assertEquals(new GearReading(0, false, true), c.vehicle.instruments().gears());
        assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.NO_DRIVE));
        Map<GridPos, Double> turning = c.vehicle.drive().coasting();
        assertTrue(turning.containsKey(new GridPos(0, 1, 3)) && !turning.containsKey(new GridPos(2, 1, 3)), "" + turning); // so o lado das rodas
        c.vehicle.toggleClutch();
        c.run(1, 0, 0, 4);
        assertTrue(c.speed() > fast);
        // sem embreagem no caminho, a tecla nao faz nada
        Craft none = finished(chassis().engine(0, 0, 3).rod(0, 0, 0).rod(0, 1, 0));
        none.vehicle.toggleClutch();
        none.vehicle.shift(1);
        none.run(1, 0, 0, 2);
        assertEquals(GearReading.NONE, none.vehicle.instruments().gears());
        assertTrue(none.speed() > 3);
    }

    /** Embreagem entre o motor e o rotor: solta, o helicoptero nao sai do chao. */
    @Test
    void theClutchStopsARotor() {
        Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2)
                .propeller(Face.UP, PropellerSize.LARGE, 0, 4, 2).propeller(Face.UP, PropellerSize.LARGE, 0, 5, 2);
        c.clutches.put(new GridPos(0, 3, 2), Face.UP);
        c.ready(new GridPos(0, 2, 1), 0);
        assertEquals(c.built.propellers().size(), c.built.parts().drive().cut().size());
        c.vehicle.toggleClutch();
        double floor = c.body.position().y();
        c.run(0, 0, 1, 5);
        assertEquals(floor, c.body.position().y(), 0.3);
        c.vehicle.toggleClutch();
        c.run(0, 0, 1, 6);
        assertTrue(c.body.position().y() > floor + 3, "" + c.body.position().y());
    }

    /** Motor em cima e um par de engrenagens ate o eixo de tras: nada grosso na altura das rodas. */
    private static Craft geared(WheelSpec spec) {
        return chassis().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).engine(1, 1, 3).plain(150, -1, 1, 3).rod(0, 0, 0).rod(0, 1, 0).wheels(spec);
    }

    private static WheelSpec spec(WheelSize size) {
        return new WheelSpec(size, Suspension.NORMAL);
    }

    @Test
    void bigWheelsRunFasterAndPushLess() {
        DriveLine small = finished(geared(spec(WheelSize.SMALL))).built.parts().lines().get(0);
        DriveLine large = finished(geared(spec(WheelSize.LARGE))).built.parts().lines().get(0);
        assertEquals(3.0, large.maxSpeed() / small.maxSpeed(), 1.0e-9);
        assertEquals(1.0 / 3.0, large.maxForce() / small.maxForce(), 1.0e-9);
        assertEquals(small.watts(), large.watts(), 1.0e-6);
        GridPos wheel = new GridPos(1, 0, 3);
        assertEquals(1.0 / 3.0, large.turns().get(wheel) / small.turns().get(wheel), 1.0e-9); // o mesmo chao com menos voltas
    }

    /** No mesmo eixo, rodas de tamanhos diferentes andam chaos diferentes. */
    @Test
    void differentSizesOnTheSameShaftJam() {
        Craft c = geared(spec(WheelSize.SMALL));
        c.blocks.put(new GridPos(-1, 0, 3), VehicleBlock.wheel(spec(WheelSize.MEDIUM)));
        assertEquals(VehicleBuilder.Advice.JAMMED, advice(finished(c)));
        // uma de cada tamanho na frente e atras, sem eixo entre elas, pode
        Craft tractor = geared(spec(WheelSize.MEDIUM));
        for (int x : new int[] {-1, 1}) {
            tractor.blocks.put(new GridPos(x, 0, 0), VehicleBlock.wheel(spec(WheelSize.SMALL)));
        }
        assertEquals(VehicleBuilder.Advice.NONE, advice(finished(tractor)));
    }

    @Test
    void enginesComeInSizes() {
        double[] force = new double[EngineSize.values().length];
        List<EngineSize> turning = java.util.Arrays.stream(EngineSize.values()).filter(e -> e.thrust() == 0.0 && e != EngineSize.REACTOR).toList();
        for (EngineSize e : turning) {
            Craft c = geared(spec(WheelSize.SMALL));
            c.blocks.put(new GridPos(1, 1, 3), VehicleBlock.engine(e));
            force[e.ordinal()] = finished(c).built.parts().lines().get(0).maxForce();
            assertEquals(e.watts(), c.built.parts().installedWatts(), 1.0e-6);
        }
        for (EngineSize e : turning) { // o dobro da potencia, o dobro da forca
            assertEquals(e.watts() * e.grip() / EngineSize.COMPACT.watts(), force[e.ordinal()] / force[0], 1.0e-9);
        }
        assertThrows(IllegalArgumentException.class, () -> new VehicleBlock(Kind.ENGINE, null, false, WheelSpec.DEFAULT));
    }

    @Test
    void builtEnginesDriveLikeTheOthers() {
        EngineSize v8 = EngineSize.built(EngineSize.Built.COMBUSTION, 160_000.0, 1_900.0, 0.36, 2_040.0);
        EngineSize motor = EngineSize.built(EngineSize.Built.ELECTRIC, 36_000.0, 900.0, 0.88, 0.0);
        assertEquals(v8, EngineSize.built(EngineSize.Built.COMBUSTION, 160_000.0, 1_900.0, 0.36, 2_040.0)); // mesmas medidas, mesmo motor
        assertFalse(v8.equals(EngineSize.HEAVY));
        assertTrue(v8.needsCare() && !v8.electric() && v8.tank() >= 64);
        assertTrue(motor.electric() && motor.volts() == 480.0 && !motor.jet() && !motor.plasma());
        assertTrue(v8.compareTo(EngineSize.ASSEMBLED) > 0 && motor.compareTo(EngineSize.COMPACT) < 0);
        assertEquals(-1, v8.ordinal());
        assertFalse(java.util.Arrays.asList(EngineSize.values()).contains(v8));
        Craft c = geared(spec(WheelSize.SMALL));
        c.blocks.put(new GridPos(1, 1, 3), VehicleBlock.engine(v8));
        double force = finished(c).built.parts().lines().get(0).maxForce();
        assertEquals(160_000.0, c.built.parts().installedWatts(), 1.0e-6);
        Craft small = geared(spec(WheelSize.SMALL));
        small.blocks.put(new GridPos(1, 1, 3), VehicleBlock.engine(EngineSize.COMPACT));
        assertEquals(1.6, force / finished(small).built.parts().lines().get(0).maxForce(), 1.0e-9); // 160 kW contra 100 kW
    }

    /** Chao plano com um degrau de 1 bloco 8 m a frente. */
    private static final TerrainView STEP = new TerrainView() {
        @Override
        public boolean isLoaded(GridPos pos) {
            return true;
        }

        @Override
        public CellShape shape(GridPos pos) {
            return pos.y() < 0 || pos.y() == 0 && pos.z() < -8 ? CellShape.FULL : CellShape.EMPTY;
        }
    };

    @Test
    void onlyBigWheelsClimbAWholeBlock() {
        for (WheelSize size : WheelSize.values()) {
            Craft c = geared(spec(size));
            c.terrain = STEP;
            finished(c);
            c.run(0, 0, 0, 2);
            double floor = c.body.position().y();
            for (int i = 0; i < 40 && c.body.position().z() > -14; i++) {
                c.run(1, 0, 0, 0.25);
            }
            c.run(0, 0, 1, 3);
            double climbed = c.body.position().y() - floor;
            assertEquals(size == WheelSize.SMALL ? 0.0 : 1.0, climbed, 0.25, size + " em " + c.body.position());
            assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 5 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 8, size + " torto");
        }
    }

    /** Alto, curto e com o peso atras: acelera tudo sem empinar, faz curva sem capotar e freia sem dar cambalhota. */
    @Test
    void aTallCarStaysOnItsWheels() {
        for (Suspension s : Suspension.values()) {
            Craft c = geared(new WheelSpec(WheelSize.LARGE, s));
            c.blocks.put(new GridPos(1, 1, 3), VehicleBlock.engine(EngineSize.HEAVY));
            c.masses.put(new GridPos(1, 1, 3), EngineSize.HEAVY.massKg());
            c.masses.put(new GridPos(-1, 1, 3), EngineSize.HEAVY.massKg());
            finished(c).run(0, 0, 0, 2);
            for (int[] keys : new int[][] {{1, 0, 0}, {1, 1, 0}, {1, -1, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 0, 1}}) {
                for (int i = 0; i < 30; i++) {
                    c.run(keys[0], keys[1], keys[2], 0.1);
                    assertTrue(Math.abs(c.vehicle.instruments().pitchDegrees()) < 30 && Math.abs(c.vehicle.instruments().rollDegrees()) < 30,
                            s + " tombou: " + c.vehicle.instruments());
                }
            }
        }
    }

    /** Rodas a 2 blocos do meio: num carro estreito e alto o jogo endurece a mola sozinho. */
    private static Craft wide(Suspension s) {
        Craft c = cabin().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).engine(1, 1, 3).plain(150, -1, 1, 3).rod(0, 0, 0).rod(0, 1, 0).rod(1, 0, 0).rod(-1, 0, 0).shaft(1, 0, 3).shaft(-1, 0, 3);
        for (int x : new int[] {-2, 2}) {
            c.wheel(x, 0, 0).wheel(x, 0, 3);
        }
        return c.wheels(new WheelSpec(WheelSize.MEDIUM, s));
    }

    /** Acelerando tudo por um degrau, uma escada de dois e lombadas, com rodas grandes e peso atras. */
    @Test
    void aMonsterTruckCrossesStairs() {
        for (Suspension s : Suspension.values()) {
            WheelSpec large = new WheelSpec(WheelSize.LARGE, s);
            Craft c = new Craft();
            c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).rod(0, 1, 0).cog(Cog.Size.SMALL, 0, 1, 4).cog(Cog.Size.LARGE, 0, 0, 5);
            for (int x : new int[] {-1, 1}) {
                c.ends(Face.EAST, Face.WEST, x, 1, 4).put(VehicleBlock.engine(EngineSize.HEAVY), 380, x, 1, 4).shaft(x, 0, 5).shaft(2 * x, 0, 5).rod(x, 0, 0).rod(2 * x, 0, 0);
                c.wheel(3 * x, 0, 0).wheel(3 * x, 0, 5);
                for (int z = 0; z < 7; z++) {
                    c.plain(z < 2 ? 25 : 200, x, 2, z);
                }
            }
            c.rod(0, 0, 0).wheels(large);
            c.terrain = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    int ahead = -pos.z();
                    int high = ahead < 14 ? 0 : ahead <= 18 ? 1 : ahead < 26 ? 0 : ahead <= 30 ? 1 : ahead <= 36 ? 2 : 0;
                    boolean bump = pos.y() == 0 && ahead > 42 && ahead < 70 && ahead % 6 == 0;
                    return pos.y() < high ? CellShape.FULL : bump ? CellShape.partial(List.of(new CellBox(0, 0, 0, 1, 0.5, 1)), Surface.DEFAULT) : CellShape.EMPTY;
                }
            };
            c.ready(new GridPos(0, 2, 1), 0).run(0, 0, 0, 2);
            double steepest = 0;
            for (int i = 0; i < 400 && c.body.position().z() > -75; i++) {
                c.run(1, 0, 0, DT);
                steepest = Math.max(steepest, Math.abs(c.vehicle.instruments().pitchDegrees()));
                assertTrue(steepest < 40 && Math.abs(c.vehicle.instruments().rollDegrees()) < 20, s + " tombou em " + c.body.position());
            }
            assertTrue(c.body.position().z() <= -75, s + " parou em " + c.body.position());
        }
    }

    /** Lombadas de meio bloco: a mola macia sacode menos o veiculo, e a dura quase nao inclina na curva. */
    @Test
    void theSuspensionChangesTheRide() {
        double[] jolt = new double[Suspension.values().length];
        double[] lean = new double[jolt.length];
        for (Suspension s : Suspension.values()) {
            Craft c = wide(s);
            c.terrain = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    boolean bump = pos.y() == 0 && pos.z() < -8 && Math.floorMod(pos.z(), 6) == 0;
                    return pos.y() < 0 ? CellShape.FULL : bump ? CellShape.partial(List.of(new CellBox(0, 0, 0, 1, 0.5, 1)), Surface.DEFAULT) : CellShape.EMPTY;
                }
            };
            finished(c);
            c.run(0, 0, 0, 2);
            assertEquals(0.0, c.vehicle.sag(0), 0.15);
            double before = 0;
            for (int i = 0; i < 200; i++) {
                c.run(c.speed() < 5 ? 1 : 0, 0, 0, DT);
                jolt[s.ordinal()] += Math.pow(c.body.velocity().y() - before, 2);
                before = c.body.velocity().y();
            }
            Craft flat = finished(wide(s));
            flat.run(1, 0, 0, 3);
            flat.run(1, 1, 0, 1.5);
            lean[s.ordinal()] = Math.abs(flat.vehicle.instruments().rollDegrees());
        }
        int soft = Suspension.SOFT.ordinal();
        int normal = Suspension.NORMAL.ordinal();
        int firm = Suspension.FIRM.ordinal();
        assertTrue(jolt[soft] < jolt[normal] && jolt[normal] < jolt[firm], "solavanco " + java.util.Arrays.toString(jolt));
        assertTrue(lean[soft] > lean[normal] && lean[normal] > lean[firm], "inclinacao " + java.util.Arrays.toString(lean));
        assertTrue(lean[soft] < 25, "inclinacao " + java.util.Arrays.toString(lean));
    }

    /** O que se ouve do motor: nada desligado ou sem carvao, um minimo parado, mais na arrancada. */
    @Test
    void theEngineIsHeardAsItWorks() {
        Craft c = finished(wide(Suspension.NORMAL));
        c.vehicle.setRunning(false);
        c.run(0, 0, 0, 5);
        assertEquals(0.0, c.vehicle.effort());
        c.vehicle.setRunning(true);
        c.run(0, 0, 0, 5);
        assertEquals(Vehicle.IDLE_EFFORT, c.vehicle.effort(), 0.02);
        c.run(1, 0, 0, 1);
        assertTrue(c.vehicle.effort() > 1.5 * Vehicle.IDLE_EFFORT && c.vehicle.effort() <= 1.0, "" + c.vehicle.effort());
        c.vehicle.setRunning(false);
        c.run(0, 0, 0, 5);
        assertEquals(0.0, c.vehicle.effort());
    }

    /** Sem carvao, da para empurrar o carro com a mao: ele solta o freio, rola e, largado, para. */
    @Test
    void aStalledCarCanBePushedByHand() {
        Craft c = finished(wide(Suspension.NORMAL));
        c.vehicle.setRunning(false);
        c.run(0, 0, 0, 2);
        c.vehicle.setPushed(true);
        for (int i = 0; i < 100; i++) {
            c.body.applyForce(new Vector3d(0, 0, -HandGrip.STRENGTH), new Vector3d(c.body.position()));
            c.run(0, 0, 0, DT);
        }
        assertTrue(c.speed() > 1.0, "a " + c.speed() + " m/s com " + c.body.massKg() + " kg");
        c.vehicle.setPushed(false);
        c.run(0, 0, 0, 6);
        assertEquals(0.0, c.speed(), 0.05);
    }

    /** A frente engrenada para girar ao contrario da de tras: uma segura a outra. */
    @Test
    void wheelsTurningAgainstEachOtherJam() {
        Craft c = chassis().engine(0, 0, 3).cog(Cog.Size.LARGE, 0, 1, 2).cog(Cog.Size.SMALL, 0, 0, 1).cog(Cog.Size.SMALL, 0, 0, 0);
        c.nodes.put(new GridPos(0, 0, 3), new DriveTrace.Node(Craft.shaft(Face.EAST, Face.WEST).ends(), new Cog(Axis.X, Cog.Size.SMALL), null, 1.0, null));
        finished(c);
        DriveLine line = c.built.parts().lines().get(0);
        assertEquals(4, line.wheels().size());
        assertTrue(line.jammed());
        assertEquals(VehicleBuilder.Advice.JAMMED, advice(c));
        c.run(1, 0, 0, 3);
        assertTrue(Math.abs(c.speed()) < 0.1 && c.vehicle.instruments().warnings().contains(VehicleState.Warning.JAMMED));
    }

    @Test
    void helicopterOfBlocksTakesOffAndHovers() {
        Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2).propeller(Face.UP, PropellerSize.LARGE, 0, 4, 2).propeller(Face.UP, PropellerSize.LARGE, 0, 5, 2);
        c.ready(new GridPos(0, 2, 1), 0);
        assertEquals(VehicleKind.HELICOPTER, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.NONE, advice(c));
        assertTrue(c.built.parts().engines().size() == 4 && c.built.parts().engines().get(0).mount().leftHanded() != c.built.parts().engines().get(1).mount().leftHanded());
        c.run(0, 0, 1, 8);
        c.run(0, 0, 0, 10);
        assertTrue(c.body.position().y() > 12, "" + c.body.position());
        assertTrue(c.body.velocity().length() < 0.3, "" + c.body.velocity());
        c.run(1, 0, 0, 6);
        assertTrue(c.speed() > 5, "" + c.speed());
        assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.OVERWEIGHT));
    }

    /** Helicoptero de rotor de verdade: cubo com 4 pas de aco em cima e, se pedido, rotor de cauda de 2 pas de madeira. */
    private static Craft realHelicopter(boolean tail) {
        Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2)
                .rotor(Face.UP, new RotorSpec(4, RotorSpec.Blade.STEEL, false), 0, 4, 2);
        for (int z = 4; z <= 8; z++) {
            c.plain(20, 0, 2, z).ends(Face.NORTH, Face.SOUTH, 0, 2, z);
        }
        if (tail) {
            c.joint(Face.NORTH, Face.EAST, 0, 2, 9).rotor(Face.EAST, new RotorSpec(2, RotorSpec.Blade.WOOD, false), 1, 2, 9);
        }
        // o nariz equilibra a cauda comprida: o peso todo bem embaixo do rotor (z = 2,5)
        c.ready(new GridPos(0, 2, 1), 0);
        double nose = c.mass.massKg() * (c.mass.center().z() - 2.5) / 3.0;
        return c.plain(nose, 0, 1, -1).ready(new GridPos(0, 2, 1), 0);
    }

    /** O rotor de cauda segura a torcao do rotor de cima; sem ele, o jogo avisa e o helicoptero gira sozinho. */
    @Test
    void aLoneRotorNeedsATailRotor() {
        Craft c = realHelicopter(true);
        assertEquals(VehicleKind.HELICOPTER, c.vehicle.kind());
        assertEquals(1, c.built.parts().engines().stream().filter(e -> e.duty() == Engine.Duty.LIFT).count(), "um disco so");
        assertEquals(VehicleBuilder.Advice.NONE, advice(c));
        c.run(0, 0, 1, 8);
        double heading = c.vehicle.instruments().headingDegrees();
        c.run(0, 0, 0, 8);
        assertTrue(c.body.position().y() > 10, "" + c.body.position());
        assertTrue(Math.abs(c.body.angularVelocity().y()) < 0.1, "girando: " + c.body.angularVelocity() + ", rumo " + heading + " -> " + c.vehicle.instruments().headingDegrees());
        heading = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 3); // e ainda vira quando o piloto pede
        assertTrue(Math.abs(Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - heading, 360)) > 20, "" + c.vehicle.instruments());
        Craft lone = realHelicopter(false);
        assertEquals(VehicleBuilder.Advice.NO_TAIL_ROTOR, advice(lone));
        lone.run(0, 0, 1, 6);
        assertTrue(Math.abs(lone.body.angularVelocity().y()) > 0.5, "nao girou: " + lone.body.angularVelocity());
    }

    /** O tamanho do rotor sai das pas: mais e mais longas sustentam mais e aguentam mais motor. */
    @Test
    void longerAndMoreBladesLiftMore() {
        RotorSpec small = new RotorSpec(2, RotorSpec.Blade.WOOD, false);
        RotorSpec mid = new RotorSpec(4, RotorSpec.Blade.STEEL, false);
        RotorSpec big = new RotorSpec(6, RotorSpec.Blade.COMPOSITE, false);
        assertEquals(5, small.diameterMeters(), 1e-9);
        assertEquals(9, mid.diameterMeters(), 1e-9);
        assertEquals(13, big.diameterMeters(), 1e-9);
        RotorSpec giant = new RotorSpec(6, RotorSpec.Blade.GIANT, false);
        assertEquals(25, giant.diameterMeters(), 1e-9);
        assertEquals(9.0e6, giant.maxWatts(), 1.0); // aguenta os motores fortes
        assertTrue(giant.maxWatts() > 5 * big.maxWatts());
        assertTrue(small.maxWatts() < mid.maxWatts() && mid.maxWatts() < big.maxWatts());
        assertThrows(IllegalArgumentException.class, () -> new RotorSpec(1, RotorSpec.Blade.WOOD, false));
        assertThrows(IllegalArgumentException.class, () -> new RotorSpec(7, RotorSpec.Blade.WOOD, false));
        double[] lift = new double[3];
        RotorSpec[] all = {small, mid, big};
        for (int i = 0; i < 3; i++) {
            Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2).rotor(Face.UP, all[i], 0, 4, 2)
                    .ready(new GridPos(0, 2, 1), 0);
            lift[i] = c.built.parts().engines().get(0).fullThrust(AirState.SEA_LEVEL_DENSITY);
        }
        assertTrue(lift[0] < lift[1] && lift[1] < lift[2], java.util.Arrays.toString(lift));
    }

    /** Dois rotores, um girando ao contrario do outro (coaxial): um anula a torcao do outro, sem rotor de cauda. */
    @Test
    void counterRotatingRotorsNeedNoTail() {
        Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2)
                .rotor(Face.UP, new RotorSpec(3, RotorSpec.Blade.STEEL, false), 0, 4, 2).rotor(Face.UP, new RotorSpec(3, RotorSpec.Blade.STEEL, true), 0, 5, 2).ready(new GridPos(0, 2, 1), 0);
        assertEquals(VehicleBuilder.Advice.NONE, advice(c));
        c.run(0, 0, 1, 6);
        c.run(0, 0, 0, 4);
        assertTrue(Math.abs(c.body.angularVelocity().y()) < 0.2 && c.body.position().y() > 6, c.body.angularVelocity() + " " + c.body.position());
    }

    /** Um segundo motor na cauda, longe do rotor: o jogo avisa antes de o piloto perder o controle. */
    @Test
    void weightFarFromTheRotorIsReported() {
        Craft c = cabin().frame(0, 1, 4).engineAlong(0, 2, 3).engineAlong(0, 2, 4).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2)
                .propeller(Face.UP, PropellerSize.LARGE, 0, 4, 2).propeller(Face.UP, PropellerSize.LARGE, 0, 5, 2).ready(new GridPos(0, 2, 1), 0);
        assertEquals(VehicleBuilder.Advice.ROTOR_OFF_CENTER, advice(c));
    }

    /** Um motor so nao segura muito peso: o painel avisa. */
    @Test
    void stoneHelicopterIsTooHeavy() {
        Craft c = cabin().engineAlong(0, 2, 3).joint(Face.SOUTH, Face.UP, 0, 2, 2).plain(20, 0, 3, 2).ends(Face.UP, Face.DOWN, 0, 3, 2).propeller(Face.UP, PropellerSize.SMALL, 0, 4, 2).propeller(Face.UP, PropellerSize.SMALL, 0, 5, 2);
        c.plain(1500, 0, 0, 1).plain(1500, 0, 0, 2).ready(new GridPos(0, 2, 1), 0);
        c.run(0, 0, 1, 5);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.OVERWEIGHT));
        assertTrue(c.body.position().y() < 5);
    }

    /** @param wing onde a asa comeca */
    private static Craft airplane(int wing) {
        return airplane(wing, true, true);
    }

    /** @param tail se a barra chega a cauda @param tips se chega as pontas das asas */
    private static Craft airplane(int wing, boolean tail, boolean tips) {
        Craft c = new Craft();
        for (int z = 0; z < 9; z++) { // as barras fazem parte da fuselagem
            if (z == 0 || z > wing + 2 && !tail) {
                c.frame(0, 1, z);
            } else {
                c.rod(0, 1, z);
            }
        }
        for (int x = 1; x <= 3 && tips; x++) {
            c.rod(x, 1, wing + 2).rod(-x, 1, wing + 2);
        }
        c.propeller(Face.NORTH, PropellerSize.MEDIUM, 0, 1, -1).engineAlong(0, 1, 0).put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 1).plain(15, 0, 2, 2);
        for (int side : new int[] {-1, 1}) {
            for (int i = 1; i <= 5; i++) {
                for (int z = wing; z <= wing + 1; z++) {
                    c.wing(Kind.WING, false, side * i, 1, z);
                }
                if (i >= 4) {
                    c.wing(Kind.CONTROL_SURFACE, false, side * i, 1, wing + 2);
                }
            }
            c.wing(Kind.CONTROL_SURFACE, false, side, 1, 8).wing(Kind.CONTROL_SURFACE, false, 2 * side, 1, 8);
            c.wheel(side, 0, wing);
        }
        c.wing(Kind.CONTROL_SURFACE, true, 0, 2, 8).wing(Kind.CONTROL_SURFACE, true, 0, 3, 8).wheel(0, 0, 7);
        return c.ready(new GridPos(0, 2, 2), 0);
    }

    @Test
    void airplaneOfBlocksFlies() {
        Craft c = airplane(2);
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        Craft tail = airplane(0);
        assertEquals(VehicleBuilder.Advice.WING_TOO_FAR_FORWARD, VehicleBuilder.advice(tail.vehicle, tail.mass, tail.drag));
        assertEquals(VehicleKind.AIRPLANE, c.vehicle.kind());
        assertEquals(10, c.built.surfaces().size());
        assertFalse(c.built.surfaces().get(new GridPos(4, 1, 4)).equals(c.built.surfaces().get(new GridPos(-4, 1, 4))));
        c.run(0, 0, 0, 2);
        c.run(0, 0, 1, 10);
        assertTrue(c.speed() > 15, "" + c.speed());
        c.run(-1, 0, 1, 4);
        c.run(0, 0, 0, 25);
        assertTrue(c.body.position().y() > 8, c.body.position() + " a " + c.speed());
        double h = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 1.5);
        c.run(-1, 0, 0, 2);
        c.run(0, 0, 0, 20);
        assertTrue(Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360) > 5);
        assertTrue(c.body.position().y() > 5, "" + c.body.position());
        assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.STALL));
    }

    /** Uma barra fina quase nao segura o vento: trocar a armacao por barras nao deixa o aviao mais lento. */
    @Test
    void rodsDoNotSlowTheAirplane() {
        Craft rods = airplane(2);
        Craft frames = airplane(2, false, false);
        rods.run(0, 0, 1, 12);
        frames.run(0, 0, 1, 12);
        assertTrue(rods.speed() > frames.speed() - 1, rods.speed() + " " + frames.speed());
    }

    private static double heading(Craft c) {
        return c.vehicle.instruments().headingDegrees();
    }

    /** Sem barra na cauda, o profundor e o leme ficam parados: puxar o manche nao levanta o nariz como antes. */
    @Test
    void surfacesOutOfReachDoNotMove() {
        Craft c = airplane(2, false, true);
        assertEquals(VehicleKind.AIRPLANE, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.LOOSE_SURFACE, advice(c));
        assertEquals(Set.of(new GridPos(4, 1, 4), new GridPos(5, 1, 4), new GridPos(-4, 1, 4), new GridPos(-5, 1, 4)), c.built.surfaces().keySet());
        c.run(0, 0, 1, 1);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.LOOSE_SURFACE));

        Craft none = airplane(2, false, false);
        assertEquals(VehicleKind.AIRPLANE, none.vehicle.kind());
        assertTrue(none.built.surfaces().isEmpty());
        none.run(0, 0, 1, 10); // sem comando nenhum ainda anda, e nada quebra
        assertTrue(none.speed() > 15, "" + none.speed());
    }

    /** A bequilha ligada vira o aviao na pista; solta, so o leme ajuda, e devagar ele nao faz nada. */
    @Test
    void aLinkedTailWheelSteersOnTheGround() {
        Craft c = airplane(2);
        assertEquals(1, c.built.parts().wheels().stream().filter(w -> w.steer() == -1.0).count());
        assertEquals(2, c.built.parts().wheels().stream().filter(w -> w.steer() == 0.0).count());
        c.run(0, 0, 0, 2);
        c.run(0, 0, 1, 1.0);
        double h = heading(c);
        c.run(0, 1, 0, 3);
        assertTrue(c.vehicle.grounded());
        assertTrue(Math.IEEEremainder(heading(c) - h, 360) > 5, h + " -> " + heading(c));
    }

    private static Craft airship(double gas) {
        // um motor atravessado gira as duas dos lados e, por um par de engrenagens, a de baixo
        Craft c = cabin().engine(0, 1, 3).cog(Cog.Size.SMALL, 1, 1, 3).cog(Cog.Size.SMALL, 1, 1, 2).shaft(-1, 1, 3);
        c.joint(Face.EAST, Face.DOWN, 0, 1, 2).propeller(Face.UP, PropellerSize.SMALL, 0, 0, 2);
        for (int x : new int[] {-2, 2}) {
            c.joint(x < 0 ? Face.EAST : Face.WEST, Face.NORTH, x, 1, 3).propeller(Face.NORTH, PropellerSize.SMALL, x, 1, 2);
        }
        for (int x = -4; x <= 4; x++) {
            for (int y = 3; y <= 11; y++) {
                for (int z = -6; z <= 9; z++) {
                    if (x == -4 || x == 4 || y == 3 || y == 11 || z == -6 || z == 9) {
                        c.put(VehicleBlock.of(Kind.ENVELOPE), 0.5, x, y, z);
                    }
                }
            }
        }
        return c.ready(new GridPos(0, 2, 1), gas);
    }

    @Test
    void airshipOfBlocksFloatsOnlyWithGas() {
        Craft c = airship(1000);
        assertEquals(VehicleKind.AIRSHIP, c.vehicle.kind());
        double used = c.built.parts().aerostat().cells().stream().mapToDouble(g -> g.massKg()).sum();
        assertEquals(c.mass.massKg() / 13.37, used, 1.0); // so o que equilibra o peso
        c.run(0, 0, 1, 10);
        assertTrue(c.body.position().y() > c.mass.center().y() + 5, c.body.position() + " " + c.vehicle.instruments() + " " + c.mass.massKg() + " gas " + used);
        c.run(1, 0, 0, 10);
        assertTrue(c.speed() > 3, "" + c.speed());
        Craft empty = airship(0);
        empty.run(0, 0, 0, 5);
        empty.vehicle.setRunning(false);
        empty.run(0, 0, 0, 5);
        assertTrue(empty.body.position().y() < empty.mass.center().y() + 5); // no chao, talvez tombado
    }

    @Test
    void withoutEngineNothingPushes() {
        Craft c = cabin().propeller(Face.NORTH, PropellerSize.SMALL, 0, 1, -1).ready(new GridPos(0, 2, 1), 0);
        assertTrue(c.built.parts().engines().isEmpty());
        assertEquals(VehicleKind.INERT, c.vehicle.kind());
    }

    /** Motor a um bloco do eixo: o rotor fica parado, e o aviso diz por que. */
    @Test
    void aRotorOutOfReachStaysStill() {
        Craft c = cabin().engineAlong(0, 2, 3).frame(0, 3, 2).propeller(Face.UP, PropellerSize.LARGE, 0, 4, 2).ready(new GridPos(0, 2, 1), 0);
        assertTrue(c.built.parts().engines().isEmpty());
        assertEquals(VehicleBuilder.Advice.LOOSE_PROPELLER, advice(c));
        c.run(0, 0, 1, 5);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.LOOSE_PROPELLER));
        assertTrue(Math.abs(c.body.velocity().y()) < 0.1 && c.body.position().y() < 4, "" + c.body.position());
    }

    /** Dois grupos separados: cada motor so alimenta a sua helice; e a perda das engrenagens chega ao empuxo. */
    @Test
    void eachEngineFeedsOnlyItsOwnPropellers() {
        Craft c = cabin().engineAlong(0, 1, 3).propeller(Face.SOUTH, PropellerSize.LARGE, 0, 1, 4)
                .engine(0, 0, 0).cog(Cog.Size.SMALL, 1, 0, 0).cog(Cog.Size.LARGE, 1, 1, 1).propeller(Face.EAST, PropellerSize.LARGE, 2, 1, 1).ready(new GridPos(0, 2, 1), 0);
        double direct = 2 * c.built.parts().engines().get(c.built.propellers().indexOf(new GridPos(0, 1, 4))).maxWatts();
        double geared = 2 * c.built.parts().engines().get(c.built.propellers().indexOf(new GridPos(2, 1, 1))).maxWatts();
        assertEquals(Math.min(PropellerSize.LARGE.maxWatts(), EngineSize.STANDARD.watts()), direct, 1.0e-6);
        assertEquals(Math.min(PropellerSize.LARGE.maxWatts(), EngineSize.STANDARD.watts() * Cog.EFFICIENCY), geared, 1.0e-6);
        assertTrue(c.built.parts().faults().isEmpty());
        assertTrue(c.built.shafts().keySet().containsAll(List.of(new GridPos(0, 1, 3), new GridPos(1, 1, 1))));
    }

    /** O eixo aparece girando junto com a helice. */
    @Test
    void shaftsTurnWithTheRotor() {
        Craft c = airplane(2);
        assertEquals(0.0, c.built.shafts().get(new GridPos(0, 1, 0)), 0.0);
        c.run(0, 0, 1, 6);
        assertTrue(Math.abs(c.built.shafts().get(new GridPos(0, 1, 0))) > 20, "" + c.built.shafts());
    }

    /** A helice de tras tambem empurra para a frente; so a de lado segue o bloco. */
    @Test
    void propellersPushTheUsefulWay() {
        Craft c = cabin().engineAlong(0, 1, 3).propeller(Face.SOUTH, PropellerSize.SMALL, 0, 1, 4).engine(0, 2, 3).propeller(Face.EAST, PropellerSize.SMALL, 1, 2, 3).ready(new GridPos(0, 2, 1), 0);
        List<Engine> e = c.built.parts().engines();
        assertEquals(new Vector3d(0, 0, -1), new Vector3d(e.get(c.built.propellers().indexOf(new GridPos(0, 1, 4))).mount().axis()));
        assertEquals(new Vector3d(1, 0, 0), new Vector3d(e.get(c.built.propellers().indexOf(new GridPos(1, 2, 3))).mount().axis()));
    }

    // ---------- caixas, diferenciais e direcao ----------

    /** Quatro rodas tracionadas: motor em cima, distribuidor no meio e um diferencial em cada eixo. */
    private static Craft allWheels(Differential axle, double front) {
        Craft c = chassis().engine(1, 1, 1).joint(Face.EAST, Face.DOWN, 0, 1, 1).divider(Differential.DISTRIBUTOR, front, 0, 0, 1);
        return c.divider(axle, 0.5, 0, 0, 0).divider(axle, 0.5, 0, 0, 3).plain(20, 0, 0, 2).ends(Face.NORTH, Face.SOUTH, 0, 0, 2);
    }

    @Test
    void aDistributorFeedsBothAxles() {
        Craft c = finished(allWheels(Differential.OPEN, 0.3));
        DriveLine line = c.built.parts().lines().get(0);
        assertFalse(line.jammed());
        assertEquals(4, line.wheels().size());
        assertEquals(3, line.splits().size());
        for (int i = 0; i < 4; i++) {
            boolean ahead = c.built.parts().wheels().get(line.wheels().get(i)).mount().z() < 2;
            assertEquals(ahead ? 0.15 : 0.35, line.shares().get(i), 1.0e-9);
        }
        assertEquals(0.0, line.wheels().stream().mapToInt(i -> i).sum() - 6.0);
        // a roda gira a metade do eixo de cima
        GridPos wheel = new GridPos(1, 0, 0);
        assertEquals(2.0, Math.abs(line.turns().get(new GridPos(0, 0, 2)) / line.turns().get(wheel)), 1.0e-9);
    }

    /** Trator: rodas grandes atras e pequenas na frente so andam juntas com um distribuidor entre os eixos. */
    @Test
    void differentAxlesNeedADistributor() {
        Craft with = allWheels(Differential.OPEN, 0.5);
        Craft without = allWheels(Differential.OPEN, 0.5);
        for (Craft c : List.of(with, without)) {
            c.blocks.replaceAll((p, b) -> b.kind() == Kind.WHEEL && p.z() > 1 ? VehicleBlock.wheel(new WheelSpec(WheelSize.LARGE, Suspension.NORMAL)) : b);
        }
        without.dividers.remove(new GridPos(0, 0, 1));
        with.ready(new GridPos(0, 2, 1), 0);
        without.ready(new GridPos(0, 2, 1), 0);
        DriveLine good = with.built.parts().lines().get(0);
        assertFalse(good.jammed());
        assertTrue(without.built.parts().lines().get(0).jammed());
        double small = Math.abs(good.turns().get(new GridPos(1, 0, 0)));
        double large = Math.abs(good.turns().get(new GridPos(1, 0, 3)));
        assertEquals(Tire.PLAIN_LARGE.radius() / Tire.PLAIN_SMALL.radius(), small / large, 1.0e-9);
        assertEquals(1.0, good.shares().stream().mapToDouble(d -> d).sum(), 1.0e-9);
    }

    /** A caixa fraca corta a forca do motor, e avisa; a forte passa tudo. */
    @Test
    void weakGearboxesSlip() {
        Craft weak = commandedBy(GearboxKind.MANUAL, 25);
        Craft strong = commandedBy(GearboxKind.INDUSTRIAL, 25);
        double torque = 300_000 / DriveBuilder.RATED_OMEGA;
        assertEquals(torque / GearboxKind.MANUAL.inputNm(), weak.built.parts().lines().get(0).overload(), 1.0e-6);
        assertTrue(strong.built.parts().lines().get(0).overload() < 0.1);
        weak.limits.put(new GridPos(1, 1, 3), torque / 2);
        double before = weak.built.parts().lines().get(0).maxForce();
        weak.ready(new GridPos(0, 2, 1), 0);
        assertEquals(0.5, weak.built.parts().lines().get(0).maxForce() / before, 1.0e-6);
        weak.run(0, 0, 0, 1);
        assertTrue(weak.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_DRIVE));
        assertEquals(VehicleBuilder.Advice.WEAK_DRIVE, VehicleBuilder.advice(weak.vehicle, weak.mass, weak.drag));
    }

    private static Craft commandedBy(GearboxKind kind, double load) {
        Craft c = chassis().cog(Cog.Size.SMALL, 0, 0, 3).cog(Cog.Size.SMALL, 0, 1, 3).shaft(1, 1, 3).engine(2, 1, 3).rod(0, 0, 0).rod(0, 1, 0);
        GridPos box = new GridPos(1, 1, 3);
        c.gearboxes.put(box, Face.WEST);
        c.kinds.put(box, kind);
        c.limits.put(box, kind.inputNm());
        return finished(c.plain(load, 0, 1, 1).plain(200, -2, 1, 3));
    }

    /** A manual fica onde o piloto a deixou; a automatica troca sozinha, e sem embreagem a manual raspa. */
    @Test
    void theManualGearboxWaitsForTheDriver() {
        Craft hand = commandedBy(GearboxKind.MANUAL, 25);
        Craft auto = commandedBy(GearboxKind.AUTOMATIC, 25);
        hand.run(1, 0, 0, 12);
        auto.run(1, 0, 0, 12);
        assertEquals(new GearReading(1, false, false), hand.vehicle.instruments().gears());
        GearReading a = auto.vehicle.instruments().gears();
        assertTrue(a.automatic() && a.gear() > 1, "" + a);
        assertTrue(auto.speed() > 1.5 * hand.speed(), auto.speed() + " e " + hand.speed());
        hand.vehicle.shift(-1);
        hand.run(1, 0, 0, 0.1);
        assertFalse(hand.vehicle.instruments().gears().automatic());
        assertEquals(GearboxKind.GRINDING_SECONDS, hand.built.parts().drive().shiftSeconds());
        assertEquals(12, commandedBy(GearboxKind.MULTI, 25).built.parts().drive().gears().size());
        assertEquals(4, commandedBy(GearboxKind.INDUSTRIAL, 25).built.parts().drive().gears().size());
    }

    /** A caixa de direcao fecha a curva, e o terminal faz a roda de dentro virar mais. */
    @Test
    void steeringPartsShapeTheTurn() {
        double[] turned = new double[2];
        for (int i = 0; i < 2; i++) {
            Craft c = chassis().engine(0, 0, 3).put(VehicleBlock.of(i == 0 ? Kind.STEERING_ROD : Kind.TIE_ROD), 8, 0, 0, 0)
                    .put(VehicleBlock.of(i == 0 ? Kind.STEERING_ROD : Kind.STEERING_BOX), 20, 0, 1, 0);
            finished(c);
            c.run(0, 0, 0, 1);
            c.run(1, 1, 0, 1);
            turned[i] = c.vehicle.steering();
            double[] front = java.util.stream.IntStream.range(0, 4).filter(k -> c.built.parts().wheels().get(k).steer() > 0).mapToDouble(c.vehicle::steering).toArray();
            assertEquals(2, front.length);
            if (i == 0) {
                assertEquals(front[0], front[1], 1.0e-12);
            } else { // para a direita: a roda da direita (x maior) e a de dentro
                assertTrue(front[1] > 1.1 * front[0] && front[0] > 0.0, front[0] + " e " + front[1]);
            }
            assertTrue(c.built.parts().wheels().stream().filter(w -> w.steer() > 0).allMatch(w -> w.geared() == w.tied()));
        }
        assertTrue(turned[1] > 1.1 * turned[0], turned[0] + " e " + turned[1]);
    }

    /** O eixo de direcao so liga pelas pontas: duas linhas lado a lado nao se misturam. */
    @Test
    void steeringShaftsOnlyJoinAtTheEnds() {
        Craft along = finished(chassis().engine(0, 0, 3).rod(0, 0, 0).put(VehicleBlock.steeringShaft(Face.UP), 8, 0, 1, 0));
        Craft across = finished(chassis().engine(0, 0, 3).rod(0, 0, 0).put(VehicleBlock.steeringShaft(Face.EAST), 8, 0, 1, 0));
        assertTrue(along.built.parts().wheels().stream().anyMatch(w -> w.steer() > 0));
        assertTrue(across.built.parts().wheels().stream().allMatch(w -> w.steer() == 0));
    }

    // ---------- esteiras ----------

    /** Cinco rodas de cada lado, a motriz atras, um diferencial entre elas e o motor na frente dele. */
    private static Craft tracked(Differential between, boolean linked, boolean belts, boolean braced) {
        Craft c = new Craft();
        for (int x : new int[] {-2, 2}) {
            for (int z = 0; z < 6; z++) {
                TrackRole role = z == 5 ? TrackRole.SPROCKET : z == 0 ? TrackRole.TENSIONER : z == 2 ? TrackRole.CARRIER : TrackRole.ROLLER;
                c.put(VehicleBlock.wheel(new WheelSpec(role, belts ? Tire.STEEL_TRACK : null)), role.massKg() + 160, x, 0, z);
                if (role == TrackRole.SPROCKET) {
                    c.nodes.put(new GridPos(x, 0, z), DriveTrace.Node.of(Map.of(x > 0 ? Face.WEST : Face.EAST, Transmission.DIRECT)));
                } else if (braced) {
                    c.put(VehicleBlock.of(Kind.TRACK_FRAME), 60, x > 0 ? 1 : -1, 0, z);
                    c.cells.put(new GridPos(x > 0 ? 1 : -1, 0, z), CellShape.partial(List.of(new CellBox(0, 0.5, 0, 1, 1, 1)), Surface.DEFAULT));
                }
                c.plain(100, x, 1, z);
            }
            c.shaft(x / 2, 0, 5);
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = 0; z < 6; z++) {
                c.plain(100, x, 1, z);
            }
        }
        c.divider(between, 0.5, 0, 0, 5).engineAlong(0, 0, 4);
        if (linked) {
            c.rod(0, 1, 5).rod(0, 2, 5).rod(0, 2, 4).rod(0, 2, 3).rod(0, 2, 2).put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 1);
        }
        c.ready(new GridPos(0, 2, 1), 0);
        return c;
    }

    @Test
    void trackPiecesFormRows() {
        VehicleParts parts = tracked(Differential.TRACK, true, true, false).built.parts();
        assertEquals(2, parts.tracks().size());
        for (TrackRow t : parts.tracks()) {
            assertEquals(6, t.wheels().size());
            assertTrue(t.tense() && t.carried() && t.linked());
            double first = parts.wheels().get(t.wheels().get(0)).mount().z();
            assertTrue(first > parts.wheels().get(t.wheels().get(5)).mount().z(), "de tras para a frente");
        }
        assertEquals(2, parts.lines().get(0).wheels().size()); // so as motrizes
        assertTrue(parts.wheels().stream().allMatch(w -> w.steer() == 0.0));
        Wheel plain = parts.wheels().get(1);
        Wheel braced = tracked(Differential.TRACK, true, true, true).built.parts().wheels().get(1);
        assertEquals(1.25, braced.capacityKg() / plain.capacityKg(), 1.0e-9);
    }

    /** O jogo diz o que falta: a esteira, a barra ate o diferencial, ou um diferencial que deixe cada lado girar. */
    @Test
    void trackAdviceNamesWhatIsMissing() {
        Craft good = tracked(Differential.TRACK, true, true, false);
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(good.vehicle, good.mass, good.drag));
        assertEquals(TrackRow.Steering.CROSS, good.vehicle.trackSteering());
        Craft bare = tracked(Differential.TRACK, true, false, false);
        assertEquals(VehicleBuilder.Advice.NO_TRACK, VehicleBuilder.advice(bare.vehicle, bare.mass, bare.drag));
        Craft loose = tracked(Differential.TRACK, false, true, false);
        assertEquals(VehicleBuilder.Advice.NO_STEERING, VehicleBuilder.advice(loose.vehicle, loose.mass, loose.drag));
    }

    @Test
    void aTrackedVehicleDrivesAndTurnsOnTheSpot() {
        Craft c = tracked(Differential.TRACK, true, true, false);
        c.run(0, 0, 0, 1);
        double heading = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 2);
        double turned = (c.vehicle.instruments().headingDegrees() - heading + 540) % 360 - 180;
        assertTrue(turned > 28, "virou " + turned);
        c.run(1, 0, 0, 3);
        assertTrue(c.speed() > 2, "" + c.speed());
    }

    /** Lajes soltas, na terra e na lama: a barriga passa por cima e ela nao para. Um degrau inteiro ela tambem sobe. */
    @Test
    void aTrackClimbsLooseSlabsAndAStep() {
        for (int mode = 0; mode < 3; mode++) {
            boolean step = mode == 2;
            Surface floor = new Surface(0.6, 0.0, mode == 1 ? Terrain.MUD : Terrain.DIRT);
            CellShape slab = CellShape.partial(List.of(new CellBox(0, 0, 0, 1, 0.5, 1)), Surface.DEFAULT);
            Craft c = tracked(Differential.TRACK, true, true, true);
            c.terrain = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    if (pos.y() < 0 || step && pos.y() == 0 && pos.z() < -8) {
                        return CellShape.solid(floor);
                    }
                    return !step && pos.y() == 0 && pos.z() < -3 && Math.floorMod(-pos.z() * 7 + pos.x() * 5, 9) == 0 ? slab : CellShape.EMPTY;
                }
            };
            c.ready(new GridPos(0, 2, 1), 0);
            c.run(0, 0, 0, 1);
            double from = c.body.position().z();
            c.run(1, 0, 0, 6);
            assertTrue(from - c.body.position().z() > 15.0, mode + ": andou " + (from - c.body.position().z()));
        }
    }

    /** Contra uma parede ela encosta e para, em vez de subir de pe. */
    @Test
    void aTrackDoesNotClimbAWall() {
        for (int high = 2; high <= 6; high += 2) {
            int tall = high;
            Craft c = tracked(Differential.TRACK, true, true, true);
            c.terrain = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    return pos.y() < 0 || pos.y() < tall && pos.z() < -8 ? CellShape.FULL : CellShape.EMPTY;
                }
            };
            c.ready(new GridPos(0, 2, 1), 0);
            c.run(0, 0, 0, 1);
            c.run(1, 0, 0, 6);
            assertEquals(0.0, c.vehicle.instruments().pitchDegrees(), 3.0);
            assertEquals(0.0, c.speed(), 0.1);
        }
    }
}
