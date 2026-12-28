package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.physics.aero.BodyDrag;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class VehicleTest {
    private static final double DT = 0.05;
    private static final double PLENTY = 1e12;

    /** Cabine de 3 × 2 × 7 blocos sobre chao plano em y = 0, com o kit de teste. */
    private static final class Rig {
        final Vehicle vehicle;
        final RigidBody body;
        final CollisionWorld world;
        final BodyDrag drag;
        final MassProperties mass;
        final Face front;
        final int id;
        double supply = PLENTY;

        Rig(VehicleKind kind, Face front, double height, double speed) {
            this.front = front;
            boolean alongX = front == Face.EAST || front == Face.WEST;
            Map<GridPos, CellShape> cells = new HashMap<>();
            MassProperties.Accumulator sum = new MassProperties.Accumulator();
            for (int a = 0; a < 3; a++) {
                for (int y = 0; y < 2; y++) {
                    for (int b = 0; b < 7; b++) {
                        GridPos p = alongX ? new GridPos(b, y, a) : new GridPos(a, y, b);
                        cells.put(p, CellShape.FULL);
                        sum.addBlock(50, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5);
                    }
                }
            }
            mass = sum.build();
            FlightAxes axes = new Cabin(List.of(new Seat(new GridPos(1, 1, 1), front)), 0).axes();
            vehicle = new Vehicle(TestKits.of(kind, mass, new GridBox(new GridPos(0, 0, 0), alongX ? new GridPos(6, 1, 2) : new GridPos(2, 1, 6)), axes), axes);
            body = new RigidBody(mass, new BodyState(new Vector3d(mass.center()).add(0, height, 0), new Quaterniond(),
                    new Vector3d(axes.forward()).mul(speed), new Vector3d()));
            drag = new BodyDrag(cells.keySet());
            world = new CollisionWorld(FLAT);
            id = world.add(body, new BodyShape(cells));
            vehicle.setRunning(true);
        }

        void run(PilotKeys keys, double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                double y = body.position().y();
                AirState air = AirState.still(y, 1);
                vehicle.tick(body, keys, supply, air, 0, FLAT, DT);
                drag.apply(body, air);
                world.wake(id);
                world.step(DT);
            }
        }

        Instruments read() {
            return vehicle.instruments();
        }

        double forwardSpeed() {
            return body.orientation().transformInverse(body.velocity(), new Vector3d()).dot(vehicle.axes().forward());
        }

        /** Mudanca de rumo para a direita desde {@code from}, em graus. */
        double turned(double from) {
            return Math.IEEEremainder(read().headingDegrees() - from, 360);
        }
    }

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

    private static PilotKeys keys(int forward, int side, int vertical) {
        return new PilotKeys(forward, side, vertical);
    }

    // ---------- cabine ----------

    @Test
    void pilotIsTheSeatNextToThePanel() {
        Seat a = new Seat(new GridPos(0, 1, 0), Face.SOUTH);
        Seat b = new Seat(new GridPos(0, 1, 5), Face.EAST);
        Cabin c = Cabin.of(List.of(b, a), Set.of(new GridPos(1, 1, 5)));
        assertEquals(Cabin.of(List.of(a, b), Set.of(new GridPos(1, 1, 5))), c);
        assertEquals(b, c.seats().get(c.pilot()));
        assertEquals(1, c.axes().forward().x(), 0);
        assertFalse(Cabin.of(List.of(a, b), Set.of()).hasPilotSeat());
        assertFalse(Cabin.of(List.of(a), Set.of(new GridPos(4, 1, 0))).hasPilotSeat());
        assertThrows(IllegalStateException.class, () -> Cabin.NONE.axes());
        assertThrows(IllegalArgumentException.class, () -> new Seat(new GridPos(0, 0, 0), Face.UP));
    }

    @Test
    void aimingFindsTheSeatOnATiltedVehicle() {
        Cabin c = Cabin.of(List.of(new Seat(new GridPos(0, 0, 0), Face.SOUTH), new Seat(new GridPos(0, 0, 3), Face.SOUTH)), Set.of(new GridPos(1, 0, 0)));
        RigidBody body = new RigidBody(MassProperties.box(100, new Vector3d(1, 1, 1), 2, 2, 2),
                new BodyState(new Vector3d(50, 70, -20), new Quaterniond().fromAxisAngleRad(0, 0.6, 0.8, 0.7), new Vector3d(), new Vector3d()));
        Vector3d eye = body.toWorld(new Vector3d(0.5, 0.5, -3), new Vector3d());
        for (int i = 0; i < 2; i++) {
            Vector3d target = body.toWorld(new Vector3d(0.5, 0.5, 0.5 + 3 * i), new Vector3d());
            if (i == 1) {
                eye = body.toWorld(new Vector3d(4, 0.5, 3.5), new Vector3d());
            }
            assertEquals(i, c.pick(body, eye, new Vector3d(target).sub(eye).normalize(), 5));
            assertEquals(-1, c.pick(body, eye, new Vector3d(eye).sub(target).normalize(), 5));
            assertEquals(-1, c.pick(body, eye, new Vector3d(target).sub(eye).normalize(), 1));
        }
        assertTrue(c.seatPoint(0, body).distance(body.toWorld(new Vector3d(0.5, 0.5, 0.5), new Vector3d())) < 1e-12);
        RigidBody still = new RigidBody(body.mass(), BodyState.atRest(new Vector3d()));
        assertEquals(0, Cabin.yawDegrees(still, Face.SOUTH), 1e-9);
        assertEquals(90, Cabin.yawDegrees(still, Face.WEST), 1e-9);
    }

    // ---------- helicoptero ----------

    @Test
    void helicopterTakesOffHoldsAndTurnsWithoutSpinning() {
        for (Face front : new Face[] {Face.SOUTH, Face.WEST}) {
            Rig r = new Rig(VehicleKind.HELICOPTER, front, 0, 0);
            assertEquals(VehicleKind.HELICOPTER, r.vehicle.kind());
            r.run(keys(0, 0, 1), 10);
            double y = r.body.position().y();
            assertTrue(y > 15, "" + y);
            r.run(PilotKeys.NONE, 10);
            double hold = r.body.position().y();
            r.run(PilotKeys.NONE, 20);
            assertEquals(hold, r.body.position().y(), 0.3);
            assertTrue(r.body.velocity().length() < 0.2, "" + r.body.velocity());
            assertTrue(r.body.angularVelocity().length() < 0.02);
            double h = r.read().headingDegrees();
            r.run(keys(0, 1, 0), 3);
            assertTrue(r.turned(h) > 45 && r.turned(h) < 130, "" + r.turned(h));
            h = r.read().headingDegrees();
            r.run(keys(0, -1, 0), 3);
            assertTrue(r.turned(h) < -30, "" + r.turned(h));
        }
    }

    @Test
    void helicopterFliesForwardAndStops() {
        Rig r = new Rig(VehicleKind.HELICOPTER, Face.SOUTH, 50, 0);
        r.run(PilotKeys.NONE, 8);
        r.run(keys(1, 0, 0), 8);
        assertTrue(r.forwardSpeed() > 8, "" + r.forwardSpeed());
        assertTrue(r.read().pitchDegrees() < -5 && r.read().pitchDegrees() > -30);
        r.run(PilotKeys.NONE, 15);
        assertTrue(r.body.velocity().length() < 1, "" + r.body.velocity());
        r.run(keys(-1, 0, 0), 5);
        assertTrue(r.forwardSpeed() < -3);
    }

    @Test
    void lackOfPowerIsReportedAndTheHelicopterSinks() {
        Rig r = new Rig(VehicleKind.HELICOPTER, Face.SOUTH, 60, 0);
        r.run(PilotKeys.NONE, 8);
        double y = r.body.position().y();
        r.supply = 20_000;
        r.run(PilotKeys.NONE, 3);
        assertTrue(r.read().warnings().contains(VehicleState.Warning.LOW_POWER));
        assertTrue(r.body.position().y() < y - 1);
        assertTrue(r.read().powerKilowatts() <= 20.5, "" + r.read().powerKilowatts());
    }

    // ---------- dirigivel ----------

    @Test
    void airshipCruisesClimbsAndTurns() {
        Rig r = new Rig(VehicleKind.AIRSHIP, Face.EAST, 20, 0);
        assertEquals(VehicleKind.AIRSHIP, r.vehicle.kind());
        r.run(PilotKeys.NONE, 20);
        double y = r.vehicle.structureState(r.body).position().y();
        assertEquals(21, y, 2);
        r.run(keys(1, 0, 0), 40);
        assertTrue(r.forwardSpeed() > 4, "" + r.forwardSpeed());
        double h = r.read().headingDegrees();
        r.run(keys(1, 1, 0), 5);
        assertTrue(r.turned(h) > 10, "" + r.turned(h));
        r.run(keys(0, 0, 1), 10);
        assertTrue(r.vehicle.structureState(r.body).position().y() > y + 10);
        r.run(keys(0, 0, -1), 10);
        r.run(PilotKeys.NONE, 60);
        assertTrue(r.body.velocity().length() < 1, "" + r.body.velocity());
        assertTrue(Math.abs(r.read().pitchDegrees()) < 10 && Math.abs(r.read().rollDegrees()) < 10);
    }

    @Test
    void airshipStateIsRelativeToTheStructure() {
        Rig r = new Rig(VehicleKind.AIRSHIP, Face.SOUTH, 20, 0);
        r.run(PilotKeys.NONE, 5);
        assertTrue(r.body.massKg() > 1.5 * r.mass.massKg()); // carrega o gas junto
        RigidBody shown = new RigidBody(r.mass, r.vehicle.structureState(r.body));
        assertTrue(shown.toWorld(new Vector3d(), new Vector3d()).distance(r.body.toWorld(new Vector3d(), new Vector3d())) < 1e-9);
    }

    // ---------- aviao ----------

    @Test
    void airplaneTakesOffTurnsAndLevels() {
        Rig r = new Rig(VehicleKind.AIRPLANE, Face.SOUTH, 0, 0);
        r.run(PilotKeys.NONE, 3);
        assertTrue(r.body.velocity().length() < 0.2);
        r.run(keys(0, 0, 1), 12); // acelera na pista
        assertTrue(r.forwardSpeed() > 15, "" + r.forwardSpeed());
        r.run(keys(-1, 0, 1), 5);
        r.run(PilotKeys.NONE, 20);
        double cruise = r.body.position().y();
        r.run(PilotKeys.NONE, 20);
        assertEquals(cruise, r.body.position().y(), 1.5); // comando solto: voo reto
        assertFalse(r.read().warnings().contains(VehicleState.Warning.STALL));
        assertTrue(r.body.position().y() > 8, "" + r.body.position());
        double h = r.read().headingDegrees();
        r.run(keys(0, 1, 0), 1.5);
        assertTrue(r.read().rollDegrees() > 5, "" + r.read());
        r.run(keys(-1, 0, 0), 2);
        assertTrue(r.turned(h) > 5, "" + r.turned(h));
        r.run(PilotKeys.NONE, 30);
        assertEquals(0, r.read().rollDegrees(), 5);
        assertTrue(r.body.position().y() > 5);
        assertEquals(VehicleState.OPERATING, r.read().state());
    }

    // ---------- carro ----------

    @Test
    void carDrivesSteersBrakesAndReverses() {
        Rig r = new Rig(VehicleKind.GROUND, Face.EAST, 0, 0);
        r.run(PilotKeys.NONE, 4);
        double ride = r.body.position().y() - r.mass.center().y();
        assertEquals(0.65, ride, 0.05); // suspenso nas rodas
        assertEquals(VehicleState.READY, r.read().state());
        r.run(keys(1, 0, 0), 5);
        double v = r.forwardSpeed();
        assertTrue(v > 6, "" + v);
        double h = r.read().headingDegrees();
        r.run(keys(1, 1, 0), 2);
        assertTrue(r.turned(h) > 10, "" + r.turned(h));
        h = r.read().headingDegrees();
        r.run(keys(1, -1, 0), 2);
        assertTrue(r.turned(h) < -10, "" + r.turned(h));
        assertTrue(Math.abs(r.read().rollDegrees()) < 25);
        double before = r.forwardSpeed();
        r.run(keys(0, 0, 1), 4);
        assertTrue(before > 5 && r.body.velocity().length() < 0.2, before + " -> " + r.body.velocity());
        r.run(keys(-1, 0, 0), 3);
        assertTrue(r.forwardSpeed() < -2);
    }

    @Test
    void abandonedCarStopsAndEngineOffDoesNothing() {
        Rig r = new Rig(VehicleKind.GROUND, Face.SOUTH, 0, 0);
        r.run(keys(1, 0, 0), 6);
        r.run(null, 6);
        assertTrue(r.body.velocity().length() < 0.2, "" + r.body.velocity());
        assertTrue(r.read().warnings().contains(VehicleState.Warning.UNMANNED));
        r.vehicle.setRunning(false);
        r.run(keys(1, 0, 0), 3);
        assertEquals(VehicleState.OFF, r.read().state());
        assertTrue(r.body.velocity().length() < 0.2);
        r.vehicle.setRunning(true);
        r.run(keys(0, 0, 0), 1);
        assertEquals(VehicleState.STARTING, r.read().state());
        r.run(keys(0, 0, 0), 2);
        assertEquals(0.15, r.read().revs(), 1e-9);
        r.supply = 0; // acabou o carvao
        r.run(keys(1, 0, 0), 1);
        assertEquals(VehicleState.OFF, r.read().state());
        assertTrue(r.read().warnings().contains(VehicleState.Warning.NO_FUEL));
    }

    // ---------- motores e painel ----------

    @Test
    void tailRotorCancelsTheMainRotor() {
        // helicoptero classico: um rotor so e um de cauda, sem configurar nada
        MassProperties m = MassProperties.box(2000, new Vector3d(), 2, 2, 6);
        FlightAxes axes = new FlightAxes(new Vector3d(0, 0, 1), new Vector3d(0, 1, 0));
        var p = new com.mechanica.physics.propulsion.Propeller(new com.mechanica.physics.propulsion.PropellerSpec(9, 5, 3, 0.4, 60, 600));
        var t = new com.mechanica.physics.propulsion.Propeller(new com.mechanica.physics.propulsion.PropellerSpec(2.5, 1.5, 3, 0.15, 5, 4000));
        Engine main = new Engine(new com.mechanica.physics.propulsion.RotorMount(p, new Vector3d(0, 2, 0), new Vector3d(0, 1, 0)), 500_000, axes);
        Engine tail = new Engine(new com.mechanica.physics.propulsion.RotorMount(t, new Vector3d(0, 0, -7), new Vector3d(1, 0, 0)), 80_000, axes);
        assertEquals(Engine.Duty.YAW, tail.duty());
        Vehicle v = new Vehicle(new VehicleParts(List.of(main, tail), List.of(), null, null, null, List.of(), List.of(), Set.of(), 0), axes);
        RigidBody b = new RigidBody(m, BodyState.atRest(new Vector3d(0, 100, 0)));
        v.setRunning(true);
        for (int i = 0; i < 600; i++) {
            v.tick(b, PilotKeys.NONE, PLENTY, AirState.still(0, 1), 0, FLAT, DT);
            b.step(DT);
        }
        assertTrue(b.angularVelocity().length() < 0.05, "" + b.angularVelocity());
        assertTrue(Math.abs(b.velocity().y()) < 0.2);
        assertTrue(Math.abs(tail.omega()) > 1);
    }

    @Test
    void tooHeavyIsReported() {
        FlightAxes axes = new FlightAxes(new Vector3d(0, 0, 1), new Vector3d(0, 1, 0));
        MassProperties light = MassProperties.box(1000, new Vector3d(1, 1, 1), 2, 2, 2);
        VehicleParts parts = TestKits.of(VehicleKind.HELICOPTER, light, new GridBox(new GridPos(0, 0, 0), new GridPos(1, 1, 1)), axes);
        Vehicle v = new Vehicle(parts, axes);
        v.setRunning(true);
        RigidBody b = new RigidBody(MassProperties.box(3000, new Vector3d(1, 1, 1), 2, 2, 2), BodyState.atRest(new Vector3d()));
        v.tick(b, PilotKeys.NONE, PLENTY, AirState.still(0, 1), 0, FLAT, DT);
        assertTrue(v.instruments().warnings().contains(VehicleState.Warning.OVERWEIGHT));
        assertThrows(IllegalArgumentException.class, () -> TestKits.of(VehicleKind.AIRSHIP, MassProperties.box(30000, new Vector3d(), 2, 2, 2),
                new GridBox(new GridPos(0, 0, 0), new GridPos(1, 1, 1)), axes));
    }

    @Test
    void panelSurvivesTheNetworkAndBadDataIsRefused() {
        Instruments a = new Instruments(VehicleKind.AIRSHIP, VehicleState.STARTING, Set.of(VehicleState.Warning.STALL, VehicleState.Warning.UNMANNED, VehicleState.Warning.TOO_LIGHT, VehicleState.Warning.GEAR_UP, VehicleState.Warning.WORN_BRAKES),
                1.5, 100, -2, 270, 5, -5, 0.5, 40, 0.75, 12.5, 95, 0.5, 8, 0.25, 0.5, 320, new FlightReading(14, 8, 0.5, 1), new GearReading(12, true, true, true, true), 0.75, 0.25, 0.5, 0.875, -1, 0.625, new OilReading(250, 180, 0.25));
        assertEquals(a, Instruments.read(a.flags(), a.values()));
        assertThrows(IllegalArgumentException.class, () -> Instruments.read(a.flags(), new float[3]));
        assertThrows(IllegalArgumentException.class, () -> Instruments.read(15, a.values()));
        assertEquals(new PilotKeys(1, -1, 0), new PilotKeys(99, -5, 0));
    }

    @Test
    void headingUsesTheCompass() {
        Rig south = new Rig(VehicleKind.GROUND, Face.SOUTH, 0, 0);
        Rig east = new Rig(VehicleKind.GROUND, Face.EAST, 0, 0);
        south.run(PilotKeys.NONE, 0.1);
        east.run(PilotKeys.NONE, 0.1);
        assertEquals(180, south.read().headingDegrees(), 1);
        assertEquals(90, east.read().headingDegrees(), 1);
    }
}
