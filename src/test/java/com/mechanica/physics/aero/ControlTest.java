package com.mechanica.physics.aero;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class ControlTest {
    private static final AirState AIR = new AirState(AirState.SEA_LEVEL_DENSITY, new Vector3d());
    private static final WingBlock WING = new WingBlock(Face.UP, Face.SOUTH, true);
    private static final WingBlock TAIL = new WingBlock(Face.UP, Face.SOUTH, false);
    private static final WingBlock FIN = new WingBlock(Face.EAST, Face.SOUTH, false);
    private static final FlightAxes AXES = new FlightAxes(new Vector3d(0, 0, 1), new Vector3d(0, 1, 0));

    private static void fill(Map<GridPos, WingBlock> m, WingBlock w, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    m.put(new GridPos(x, y, z), w);
                }
            }
        }
    }

    // ---------- asas a partir de blocos ----------

    @Test
    void rectangularWingHasTheRightAreaCenterAndAspect() {
        Map<GridPos, WingBlock> m = new HashMap<>();
        fill(m, TAIL, 0, 11, 0, 0, 0, 2); // 12 × 3, frente em +Z
        List<WingStrip> s = WingBuilder.build(m, m.keySet());
        assertEquals(6, s.size());
        assertEquals(36, s.stream().mapToDouble(w -> w.surface().areaM2()).sum(), 1e-9);
        for (WingStrip w : s) {
            assertEquals(4, w.surface().airfoil().aspectRatio(), 1e-9);
            assertEquals(3, w.chordMeters(), 1e-9);
            assertEquals(3 - 0.75, w.surface().position().z(), 1e-9); // 1/4 da corda atras do bordo de ataque
            assertEquals(0.5, w.surface().position().y(), 1e-9);
        }
        assertEquals(6, s.stream().mapToDouble(w -> w.surface().position().x()).average().orElse(0), 1e-9);
    }

    @Test
    void everyOrientationIsEquivalent() {
        // mesma asa apontada para cada lado: o ponto de aplicacao gira junto
        for (Face up : Face.values()) {
            for (Face forward : Face.values()) {
                if (up.axis() == forward.axis()) {
                    continue;
                }
                WingBlock k = new WingBlock(up, forward, false);
                Map<GridPos, WingBlock> m = new HashMap<>();
                GridPos f = new GridPos(0, 0, 0).relative(forward);
                m.put(new GridPos(5, 5, 5), k);
                m.put(new GridPos(5 + f.x(), 5 + f.y(), 5 + f.z()), k);
                WingStrip s = WingBuilder.build(m, m.keySet()).get(0);
                // centro dos dois blocos + 1/4 da corda para a frente (0,5 m)
                Vector3d expected = new Vector3d(5.5, 5.5, 5.5).fma(1.0, new Vector3d(f.x(), f.y(), f.z()));
                assertTrue(expected.distance(new Vector3d(s.surface().position())) < 1e-9, up + " " + forward + " " + s.surface().position());
            }
        }
    }

    @Test
    void halvesAcrossTheFuselageWorkAsOneWing() {
        Map<GridPos, WingBlock> m = new HashMap<>();
        fill(m, WING, -5, -1, 0, 0, 0, 1);
        fill(m, WING, 1, 5, 0, 0, 0, 1);
        Set<GridPos> solid = new HashSet<>(m.keySet());
        double apart = WingBuilder.build(m, solid).get(0).surface().airfoil().aspectRatio();
        assertEquals(2.5, apart, 1e-9);
        solid.add(new GridPos(0, 0, 0));
        solid.add(new GridPos(0, 0, 1));
        double joined = WingBuilder.build(m, solid).get(0).surface().airfoil().aspectRatio();
        assertEquals(121.0 / 22, joined, 1e-9); // 11 de vao, 22 de area com a fuselagem
    }

    @Test
    void taperedAndSweptShapesMoveTheForce() {
        Map<GridPos, WingBlock> m = new HashMap<>();
        for (int x = 0; x < 6; x++) {
            fill(m, TAIL, x, x, 0, 0, -x, 0); // delta: cada coluna um bloco mais larga
        }
        List<WingStrip> s = WingBuilder.build(m, m.keySet());
        assertEquals(1, s.get(0).chordMeters(), 1e-9);
        assertEquals(6, s.get(5).chordMeters(), 1e-9);
        assertTrue(s.get(5).surface().position().z() < s.get(0).surface().position().z());
        // rolagem: uma asa girando e freada pelo proprio ar
        Map<GridPos, WingBlock> w = new HashMap<>();
        fill(w, TAIL, -6, 5, 0, 0, 0, 1);
        RigidBody b = new RigidBody(MassProperties.box(500, new Vector3d(0, 0.5, 1), 12, 1, 2), new BodyState(new Vector3d(), new Quaterniond(),
                new Vector3d(0, 0, 40), new Vector3d(0, 0, 2)));
        for (WingStrip strip : WingBuilder.build(w, w.keySet())) {
            strip.surface().apply(b, AIR);
        }
        assertTrue(b.torque().z() < -100);
    }

    // ---------- superficies moveis ----------

    @Test
    void flapsAreEffectiveButLimitedByTheActuator() {
        Map<GridPos, WingBlock> m = new HashMap<>();
        fill(m, TAIL, 0, 0, 0, 0, 0, 3);
        WingStrip strip = WingBuilder.build(m, m.keySet()).get(0);
        double last = 0;
        for (double e : new double[] {0.1, 0.25, 0.5, 0.99, 1}) {
            double t = new ControlSurface(strip, e, 0.4, 1, 1000).effectiveness();
            assertTrue(t > last && t <= 1);
            last = t;
        }
        assertEquals(0.8 * 0.609, new ControlSurface(strip, 0.25, 0.4, 1, 1000).effectiveness(), 0.001); // 1/4 da corda: 0,61 na teoria
        ControlSurface c = new ControlSurface(strip, 0.5, 0.4, 1, 500);
        assertEquals(0.4, c.reachable(100), 1e-12);
        double q = 5000;
        assertTrue(c.reachable(q) < 0.4);
        assertEquals(500, c.hingeTorque(c.reachable(q), q), 1e-9);
        assertTrue(c.at(0.3).airfoil().at(0).lift() > 0 && c.at(-0.3).airfoil().at(0).lift() < 0);
    }

    /** Aviao de blocos: fuselagem, asa com ailerons nas pontas, cauda com profundor e leme. */
    private static final class Plane {
        final RigidBody body;
        final BodyDrag drag;
        final List<LiftingSurface> fixed = new ArrayList<>();
        final FlightControls controls;

        Plane(double speed, double noseMass) {
            Set<GridPos> hull = new HashSet<>();
            for (int z = 0; z < 12; z++) {
                hull.add(new GridPos(0, 0, z));
            }
            MassProperties.Accumulator mass = new MassProperties.Accumulator();
            hull.forEach(p -> mass.addBlock(70, p.x() + 0.5, 0.5, p.z() + 0.5));
            mass.addBlock(noseMass, 0.5, 0.5, 11.5);
            Map<GridPos, WingBlock> wing = new HashMap<>();
            fill(wing, WING, -6, -1, 0, 0, 6, 7);
            fill(wing, WING, 1, 6, 0, 0, 6, 7);
            Map<GridPos, WingBlock> tail = new HashMap<>();
            fill(tail, TAIL, -2, -1, 0, 0, 0, 1);
            fill(tail, TAIL, 1, 2, 0, 0, 0, 1);
            Map<GridPos, WingBlock> fin = new HashMap<>();
            fill(fin, FIN, 0, 0, 1, 2, 0, 1);
            Set<GridPos> solid = new HashSet<>(hull);
            for (Map<GridPos, WingBlock> m : List.of(wing, tail, fin)) {
                solid.addAll(m.keySet());
                m.keySet().forEach(p -> mass.addBlock(20, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
            }
            body = new RigidBody(mass.build(), new BodyState(new Vector3d(0, 500, 0), new Quaterniond(), new Vector3d(0, 0, speed), new Vector3d()));
            drag = new BodyDrag(hull);
            List<ControlSurface> moving = new ArrayList<>();
            for (WingStrip s : WingBuilder.build(wing, solid)) {
                if (Math.abs(s.surface().position().x() - 0.5) > 4) {
                    moving.add(new ControlSurface(s, 0.25, 0.35, 2, 5000));
                } else {
                    fixed.add(s.surface());
                }
            }
            for (Map<GridPos, WingBlock> m : List.of(tail, fin)) {
                WingBuilder.build(m, solid).forEach(s -> moving.add(new ControlSurface(s, 0.4, 0.4, 2, 5000)));
            }
            controls = new FlightControls(moving, null);
        }

        void fly(PilotInput in, StabilityAssist assist, int ticks) {
            for (int i = 0; i < ticks; i++) {
                controls.update(assist.apply(in, body, AXES), body, AXES, AIR, 0.05);
                body.applyGravity(1);
                drag.apply(body, AIR);
                fixed.forEach(s -> s.apply(body, AIR));
                controls.apply(body, AIR);
                body.applyForce(body.orientation().transform(new Vector3d(0, 0, 1500), new Vector3d()), body.position()); // motor
                body.step(0.05);
            }
        }

        Vector3d up() {
            return body.orientation().transform(new Vector3d(0, 1, 0), new Vector3d());
        }

        Vector3d nose() {
            return body.orientation().transform(new Vector3d(0, 0, 1), new Vector3d());
        }
    }

    @Test
    void rolesComeFromTheGeometry() {
        Plane p = new Plane(40, 300);
        for (int i = 0; i < p.controls.surfaces().size(); i++) {
            LiftingSurface s = p.controls.surfaces().get(i).strip().surface();
            FlightControls.Role expected = s.up().x() != 0 ? FlightControls.Role.RUDDER
                    : s.position().z() > 5 ? FlightControls.Role.AILERON : FlightControls.Role.ELEVATOR;
            assertEquals(expected, p.controls.role(i, p.body, AXES), "" + s.position());
        }
    }

    @Test
    void eachCommandTurnsTheRightWay() {
        // -X e a direita de quem olha para +Z
        Plane up = new Plane(40, 300);
        Plane neutral = new Plane(40, 300);
        up.fly(new PilotInput(1, 0, 0), StabilityAssist.OFF, 10);
        neutral.fly(PilotInput.NEUTRAL, StabilityAssist.OFF, 10);
        assertTrue(up.nose().y > neutral.nose().y + 0.05);
        Plane roll = new Plane(40, 300);
        roll.fly(new PilotInput(0, 1, 0), StabilityAssist.OFF, 10);
        assertTrue(roll.up().x < -0.05, "" + roll.up()); // inclina para a direita
        Plane yaw = new Plane(40, 300);
        yaw.fly(new PilotInput(0, 0, 1), StabilityAssist.OFF, 10);
        assertTrue(yaw.nose().x < -0.02, "" + yaw.nose());
        Plane left = new Plane(40, 300);
        left.fly(new PilotInput(0, -1, 0), StabilityAssist.OFF, 10);
        assertTrue(left.up().x > 0.05);
    }

    @Test
    void actuatorsMoveAtTheirSpeedAndLoseEffectWithoutAir() {
        Plane p = new Plane(40, 300);
        p.controls.update(new PilotInput(1, 0, 0), p.body, AXES, AIR, 0.05);
        double max = 0;
        for (double d : p.controls.deflections()) {
            max = Math.max(max, Math.abs(d));
        }
        assertEquals(0.1, max, 1e-9); // 2 rad/s por 0,05 s
        RigidBody still = new RigidBody(p.body.mass(), BodyState.atRest(new Vector3d()));
        p.controls.apply(still, AIR);
        assertEquals(0, still.torque().length(), 0); // parado, leme nao faz nada
    }

    @Test
    void assistedFlightLevelsItselfAndTurnsOnCommand() {
        Plane p = new Plane(45, 300);
        p.fly(new PilotInput(0, 0.5, 0), StabilityAssist.STANDARD, 30);
        assertTrue(p.up().x < -0.1); // inclinou para a direita
        double heading = Math.atan2(p.nose().x, p.nose().z);
        p.fly(new PilotInput(0.3, 0.05, 0), StabilityAssist.STANDARD, 60);
        assertTrue(Math.atan2(p.nose().x, p.nose().z) < heading - 0.1, "nao fez a curva"); // direita = -X
        p.fly(PilotInput.NEUTRAL, StabilityAssist.STANDARD, 600);
        assertTrue(p.up().y > 0.97, "nao nivelou: " + p.up());
        assertTrue(p.body.angularVelocity().length() < 0.1);
        assertTrue(p.body.velocity().length() > 20);
    }

    @Test
    void assistSavesASlightlyUnstableAircraftButNotAnyOne() {
        Plane free = new Plane(45, 160); // centro de massa ~0,2 m atras do ideal
        Plane helped = new Plane(45, 160);
        free.fly(PilotInput.NEUTRAL, StabilityAssist.OFF, 400);
        helped.fly(PilotInput.NEUTRAL, StabilityAssist.STANDARD, 400);
        assertTrue(helped.up().y > 0.9, "" + helped.up());
        assertTrue(helped.body.angularVelocity().length() < 0.2);
        assertTrue(free.up().y < 0.6, "" + free.up());
        Plane hopeless = new Plane(45, 1); // ~0,8 m atras: as superficies nao dao conta
        double lowest = 1;
        for (int i = 0; i < 400; i++) {
            hopeless.fly(PilotInput.NEUTRAL, StabilityAssist.STANDARD, 1);
            lowest = Math.min(lowest, hopeless.up().y);
        }
        assertTrue(lowest < 0);
    }

    @Test
    void stateIsRestoredAndInvalidInputsAreRejected() {
        Plane p = new Plane(40, 300);
        p.fly(new PilotInput(0.7, -0.3, 0.2), StabilityAssist.OFF, 5);
        double[] d = p.controls.deflections();
        assertArray(d, new FlightControls(p.controls.surfaces(), d).deflections());
        assertThrows(IllegalArgumentException.class, () -> new FlightControls(p.controls.surfaces(), new double[1]));
        d[0] = Double.NaN;
        assertThrows(IllegalArgumentException.class, () -> new FlightControls(p.controls.surfaces(), d));
        assertThrows(IllegalArgumentException.class, () -> new PilotInput(2, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PilotInput(Double.NaN, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new WingBlock(Face.UP, Face.DOWN, false));
        assertThrows(IllegalArgumentException.class, () -> new FlightAxes(new Vector3d(1, 0, 0), new Vector3d(1, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> new ControlSurface(p.controls.surfaces().get(0).strip(), 0, 0.3, 1, 1));
    }

    private static void assertArray(double[] a, double[] b) {
        assertEquals(a.length, b.length);
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i], b[i], 0);
        }
    }
}
