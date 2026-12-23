package com.mechanica.physics.aero;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class AeroTest {
    private static final double RHO = AirState.SEA_LEVEL_DENSITY;
    private static final AirState AIR = new AirState(RHO, new Vector3d());
    private static final Vector3d FORWARD = new Vector3d(0, 0, 1);
    private static final Vector3d UP = new Vector3d(0, 1, 0);

    private static Set<GridPos> box(int x, int y, int z) {
        Set<GridPos> s = new HashSet<>();
        for (int i = 0; i < x; i++) {
            for (int j = 0; j < y; j++) {
                for (int k = 0; k < z; k++) {
                    s.add(new GridPos(i, j, k));
                }
            }
        }
        return s;
    }

    private static RigidBody body(Set<GridPos> blocks, double blockMass, Quaterniond q, Vector3d v, Vector3d w) {
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        blocks.forEach(p -> m.addBlock(blockMass, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
        return new RigidBody(m.build(), new BodyState(new Vector3d(0, 500, 0), q, v, w));
    }

    // ---------- perfil ----------

    @Test
    void liftIsLinearThenStalls() {
        Airfoil a = Airfoil.flat(6);
        assertEquals(2 * Math.PI * 0.75, a.liftSlope(), 1e-12);
        assertEquals(0, a.at(0).lift(), 0);
        assertEquals(2 * a.at(0.05).lift(), a.at(0.1).lift(), 1e-12);
        double peak = 0;
        double peakAngle = 0;
        for (double d = 0; d < 40; d += 0.1) {
            double l = a.at(Math.toRadians(d)).lift();
            if (l > peak) {
                peak = l;
                peakAngle = d;
            }
        }
        assertTrue(peak > 0.9 && peak < 1.3, "" + peak);
        assertTrue(peakAngle > 11 && peakAngle < 17, "" + peakAngle);
        assertTrue(a.at(Math.toRadians(20)).lift() < peak);
        assertTrue(a.at(Math.toRadians(20)).stalled());
        assertFalse(a.at(Math.toRadians(8)).stalled());
        assertTrue(a.at(Math.toRadians(20)).drag() > 3 * a.at(Math.toRadians(8)).drag());
        assertTrue(Airfoil.cambered(6).at(0).lift() > 0.2);
        // asa comprida rende mais
        assertTrue(Airfoil.flat(12).at(0.1).lift() / Airfoil.flat(12).at(0.1).drag() > Airfoil.flat(3).at(0.1).lift() / Airfoil.flat(3).at(0.1).drag());
    }

    @Test
    void coefficientsAreContinuousAtEveryAngle() {
        for (Airfoil a : List.of(Airfoil.flat(5), Airfoil.cambered(8))) {
            double lift = a.at(-Math.PI).lift();
            double drag = a.at(-Math.PI).drag();
            for (double x = -Math.PI; x <= Math.PI; x += 0.001) {
                Airfoil.Coefficients c = a.at(x);
                assertTrue(Math.abs(c.lift() - lift) < 0.03 && Math.abs(c.drag() - drag) < 0.03, "salto em " + x);
                assertTrue(c.drag() > 0);
                lift = c.lift();
                drag = c.drag();
            }
            assertEquals(a.at(-Math.PI).lift(), lift, 0.03);
        }
    }

    @Test
    void surfaceForceHasTheRightDirectionAndSize() {
        LiftingSurface s = new LiftingSurface(new Vector3d(), FORWARD, UP, 10, Airfoil.flat(6));
        // nivelado e afundando 0,1 rad: ar vem de baixo
        RigidBody b = new RigidBody(MassProperties.box(100, new Vector3d(), 1, 1, 1), new BodyState(new Vector3d(), new Quaterniond(),
                new Vector3d(0, -30 * Math.sin(0.1), 30 * Math.cos(0.1)), new Vector3d()));
        LiftingSurface.Load l = s.load(b, AIR);
        assertEquals(0.1, l.alphaRad(), 1e-12);
        assertEquals(0.5 * RHO * 900 * 10 * Airfoil.flat(6).liftSlope() * 0.1, l.liftNewtons(), 1e-6);
        assertTrue(l.force().y > 0);
        assertEquals(0, l.force().x, 0);
        assertEquals(-l.dragNewtons() * 30, l.force().dot(b.velocity()), 1e-6); // sustentacao nao trabalha
        // vento de frente vale o mesmo que andar
        RigidBody still = new RigidBody(b.mass(), BodyState.atRest(new Vector3d()));
        AirState wind = new AirState(RHO, new Vector3d(0, 30 * Math.sin(0.1), -30 * Math.cos(0.1)));
        assertEquals(0, l.force().distance(s.load(still, wind).force()), 1e-9);
    }

    // ---------- arrasto dos blocos ----------

    @Test
    void referenceAreaIsTheSilhouette() {
        BodyDrag d = new BodyDrag(box(3, 2, 7));
        assertEquals(6, d.referenceArea(Face.NORTH), 0);
        assertEquals(14, d.referenceArea(Face.EAST), 0);
        assertEquals(21, d.referenceArea(Face.UP), 0);
        // tubo oco: a frente ainda e a silhueta, sem contar o interior duas vezes
        Set<GridPos> tube = box(5, 5, 9);
        tube.removeIf(p -> p.x() > 0 && p.x() < 4 && p.y() > 0 && p.y() < 4);
        assertEquals(16, new BodyDrag(tube).referenceArea(Face.SOUTH), 0);
        assertTrue(new BodyDrag(box(40, 10, 40)).panelCount() <= 96);
    }

    @Test
    void fallingBodyReachesTerminalVelocity() {
        Set<GridPos> blocks = box(3, 3, 3);
        RigidBody b = body(blocks, 70, new Quaterniond(), new Vector3d(), new Vector3d());
        BodyDrag d = new BodyDrag(blocks);
        for (int i = 0; i < 2000; i++) {
            b.applyGravity(1);
            d.apply(b, AIR);
            b.step(0.05);
        }
        double expected = Math.sqrt(2 * 27 * 70 * Constants.STANDARD_GRAVITY / (RHO * 1.1 * 9));
        assertEquals(expected, -b.velocity().y(), 0.01 * expected);
        assertEquals(0, b.velocity().x(), 1e-9);
    }

    @Test
    void dragNeverAddsEnergyAndSlowsRotation() {
        Random r = new Random(32);
        for (int trial = 0; trial < 40; trial++) {
            Set<GridPos> blocks = box(1 + r.nextInt(6), 1 + r.nextInt(3), 1 + r.nextInt(8));
            blocks.removeIf(p -> !p.equals(new GridPos(0, 0, 0)) && r.nextInt(4) == 0);
            RigidBody b = body(blocks, 70, new Quaterniond().fromAxisAngleRad(r.nextGaussian(), 1, r.nextGaussian(), r.nextDouble() * 6),
                    new Vector3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).mul(40), new Vector3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()));
            BodyDrag d = new BodyDrag(blocks);
            double e = b.kineticEnergy();
            for (int i = 0; i < 200; i++) {
                d.apply(b, AIR);
                b.step(0.05);
                assertTrue(b.kineticEnergy() <= e * (1 + 1e-6), "energia subiu no caso " + trial);
                e = b.kineticEnergy();
            }
        }
        Set<GridPos> plank = box(1, 5, 9);
        RigidBody spin = body(plank, 70, new Quaterniond(), new Vector3d(), new Vector3d(0, 5, 0));
        BodyDrag d = new BodyDrag(plank);
        for (int i = 0; i < 400; i++) {
            d.apply(spin, AIR);
            spin.step(0.05);
        }
        assertTrue(spin.angularVelocity().y() < 3 && spin.angularVelocity().y() > 0);
        assertEquals(0, new BodyDrag(plank).apply(spin, new AirState(0, new Vector3d())).length(), 0);
    }

    // ---------- estabilidade e voo ----------

    /** Planador: fuselagem de 3x1x9, asa e cauda. {@code nose} e a massa extra na ponta. */
    private record Glider(RigidBody body, BodyDrag drag, List<LiftingSurface> surfaces) {}

    private static Glider glider(boolean tail, double nose) {
        Set<GridPos> hull = box(1, 1, 9);
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        hull.forEach(p -> m.addBlock(70, p.x() + 0.5, 0.5, p.z() + 0.5));
        m.addBlock(nose, 0.5, 0.5, 8.5);
        LiftingSurface wing = new LiftingSurface(new Vector3d(0.5, 0.5, 5), FORWARD, UP, 24, Airfoil.cambered(8));
        LiftingSurface stabilizer = new LiftingSurface(new Vector3d(0.5, 0.5, 0), new Vector3d(0, -0.05, 1).normalize(),
                new Vector3d(0, 1, 0.05).normalize(), 6, Airfoil.flat(4));
        LiftingSurface fin = new LiftingSurface(new Vector3d(0.5, 1.5, 0), FORWARD, new Vector3d(1, 0, 0), 4, Airfoil.flat(2));
        RigidBody b = new RigidBody(m.build(), new BodyState(new Vector3d(0, 500, 0), new Quaterniond(), new Vector3d(0, 0, 20), new Vector3d()));
        return new Glider(b, new BodyDrag(hull), tail ? List.of(wing, stabilizer, fin) : List.of(wing));
    }

    @Test
    void tailsMakeAircraftStableAndTheAnalysisKnows() {
        Glider good = glider(true, 200);
        StabilityAnalysis s = StabilityAnalysis.of(good.body, good.drag, good.surfaces, FORWARD, UP, 20, RHO);
        assertTrue(s.pitchStable() && s.yawStable(), s.toString());
        assertTrue(s.marginMeters() > 0);
        Glider tailless = glider(false, 0.001);
        StabilityAnalysis bad = StabilityAnalysis.of(tailless.body, tailless.drag, tailless.surfaces, FORWARD, UP, 20, RHO);
        assertFalse(bad.pitchStable());
        assertTrue(Math.abs(bad.yawStiffness()) < 0.05 * s.yawStiffness()); // sem deriva fica neutro: nada o realinha
        // peso atras reduz a margem
        assertTrue(StabilityAnalysis.of(glider(true, 1).body, good.drag, good.surfaces, FORWARD, UP, 20, RHO).marginMeters() < s.marginMeters());
    }

    @Test
    void aStableGliderSettlesIntoASteadyGlideAndRecoversFromAGust() {
        Glider g = glider(true, 200);
        double[] sink = new double[2];
        for (int i = 0; i < 4000; i++) {
            AirState air = i >= 2000 && i < 2020 ? new AirState(RHO, new Vector3d(0, 4, 0)) : AIR; // rajada de 1 s
            g.body.applyGravity(1);
            g.drag.apply(g.body, air);
            g.surfaces.forEach(s -> s.apply(g.body, air));
            g.body.step(0.05);
            if (i == 1999 || i == 3999) {
                sink[i / 2000] = g.body.velocity().y();
            }
        }
        double forward = Math.hypot(g.body.velocity().x(), g.body.velocity().z());
        assertTrue(forward > 10 && forward < 60, "" + forward);
        assertTrue(sink[1] < 0 && forward / -sink[1] > 5, "planeio " + forward / -sink[1]); // anda bem mais do que cai
        assertEquals(sink[0], sink[1], 0.1 * Math.abs(sink[0])); // voltou ao mesmo planeio
        assertTrue(g.body.angularVelocity().length() < 0.02);
        assertTrue(g.body.orientation().transform(new Vector3d(UP), new Vector3d()).y > 0.9);
    }

    @Test
    void anUnstableOneTumbles() {
        Glider g = glider(false, 0.001);
        double lowest = 1;
        for (int i = 0; i < 400; i++) {
            g.body.applyGravity(1);
            g.drag.apply(g.body, AIR);
            g.surfaces.forEach(s -> s.apply(g.body, AIR));
            g.body.step(0.05);
            lowest = Math.min(lowest, g.body.orientation().transform(new Vector3d(UP), new Vector3d()).y);
        }
        assertTrue(lowest < 0, "nao capotou");
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new BodyDrag(Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Airfoil(0, 0, 0.2, 0.01));
        assertThrows(IllegalArgumentException.class, () -> new LiftingSurface(new Vector3d(), FORWARD, FORWARD, 1, Airfoil.flat(4)));
        assertThrows(IllegalArgumentException.class, () -> new LiftingSurface(new Vector3d(), FORWARD, UP, 0, Airfoil.flat(4)));
        Glider g = glider(true, 1);
        assertThrows(IllegalArgumentException.class, () -> StabilityAnalysis.of(g.body, g.drag, g.surfaces, FORWARD, UP, 0, RHO));
    }
}
