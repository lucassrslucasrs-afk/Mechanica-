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

/** O formato da asa muda o voo: diedro, cauda em V, enflechamento e biplano. Frente = sul (+z), envergadura em x. */
class WingShapeTest {
    private static final double RHO = AirState.SEA_LEVEL_DENSITY;
    private static final AirState AIR = new AirState(RHO, new Vector3d());
    private static final Vector3d FORWARD = new Vector3d(0, 0, 1);
    private static final Vector3d UP = new Vector3d(0, 1, 0);
    private static final double TILT = Math.toRadians(22.5);

    /** Fuselagem de 1x1x11 em x = 0, com 70 kg por bloco. */
    private static Set<GridPos> hull() {
        Set<GridPos> s = new HashSet<>();
        for (int z = 0; z < 11; z++) {
            s.add(new GridPos(0, 1, z));
        }
        return s;
    }

    private static RigidBody body(Set<GridPos> hull, double noseKg) {
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        hull.forEach(p -> m.addBlock(70, p.x() + 0.5, p.y() + 0.5, p.z() + 0.5));
        m.addBlock(noseKg, 0.5, 1.5, 10.5);
        return new RigidBody(m.build(), new BodyState(new Vector3d(0, 500, 0), new Quaterniond(), new Vector3d(0, 0, 25), new Vector3d()));
    }

    /** Asa de 6 blocos de cada lado, corda 2, em y; {@code roll} inclina cada metade para o meio (diedro). */
    private static void wing(Map<GridPos, WingBlock> out, int y, int z, double roll, boolean cambered) {
        for (int x = 1; x <= 6; x++) {
            for (int c = 0; c < 2; c++) {
                out.put(new GridPos(x, y, z + c), new WingBlock(Face.UP, Face.SOUTH, cambered, roll));
                out.put(new GridPos(-x, y, z + c), new WingBlock(Face.UP, Face.SOUTH, cambered, -roll));
            }
        }
    }

    private static List<LiftingSurface> surfaces(Map<GridPos, WingBlock> wings, Set<GridPos> hull) {
        Set<GridPos> solid = new HashSet<>(hull);
        solid.addAll(wings.keySet());
        return WingBuilder.build(wings, solid).stream().map(WingStrip::surface).toList();
    }

    /** Asa na frente do peso, cauda reta e deriva la atras. */
    private static List<LiftingSurface> plane(double dihedral) {
        Map<GridPos, WingBlock> w = new HashMap<>();
        wing(w, 1, 6, dihedral, true);
        for (int x = 1; x <= 2; x++) {
            w.put(new GridPos(x, 1, 0), new WingBlock(Face.UP, Face.SOUTH, false));
            w.put(new GridPos(-x, 1, 0), new WingBlock(Face.UP, Face.SOUTH, false));
        }
        w.put(new GridPos(0, 2, 0), new WingBlock(Face.EAST, Face.SOUTH, false));
        w.put(new GridPos(0, 3, 0), new WingBlock(Face.EAST, Face.SOUTH, false));
        return surfaces(w, hull());
    }

    @Test
    void dihedralRightsTheWingsInASideslip() {
        RigidBody b = body(hull(), 300);
        BodyDrag drag = new BodyDrag(hull());
        double weight = b.massKg() * 9.81;
        StabilityAnalysis flat = StabilityAnalysis.of(b, drag, plane(0), FORWARD, UP, 25, RHO);
        StabilityAnalysis dihedral = StabilityAnalysis.of(b, drag, plane(TILT), FORWARD, UP, 25, RHO);
        StabilityAnalysis anhedral = StabilityAnalysis.of(b, drag, plane(-TILT), FORWARD, UP, 25, RHO);
        assertTrue(dihedral.rollStiffness() > flat.rollStiffness() && flat.rollStiffness() > anhedral.rollStiffness(), flat + " / " + dihedral + " / " + anhedral);
        assertTrue(dihedral.rollStable(weight, 13), dihedral.toString());
        assertFalse(anhedral.rollStable(weight, 13));
        // a asa inclinada sustenta na direcao dela, e as duas metades continuam uma asa so
        List<LiftingSurface> s = plane(TILT);
        assertTrue(s.stream().anyMatch(x -> x.up().x() < -0.3) && s.stream().anyMatch(x -> x.up().x() > 0.3));
        assertEquals(plane(0).get(0).airfoil().aspectRatio(), s.get(0).airfoil().aspectRatio(), 1e-9);
    }

    /** Cauda em V: duas superficies a 45 graus fazem o papel de estabilizador e de deriva. */
    @Test
    void aVTailIsBothStabilizerAndFin() {
        Map<GridPos, WingBlock> w = new HashMap<>();
        wing(w, 1, 6, 0, true);
        double v = Math.toRadians(45);
        Map<GridPos, WingBlock> tail = new HashMap<>();
        for (int x = 1; x <= 3; x++) {
            for (int c = 0; c < 2; c++) {
                tail.put(new GridPos(x, 2, c), new WingBlock(Face.UP, Face.SOUTH, false, -v));
                tail.put(new GridPos(-x, 2, c), new WingBlock(Face.UP, Face.SOUTH, false, v));
            }
        }
        Set<GridPos> hull = hull();
        RigidBody b = body(hull, 300);
        BodyDrag drag = new BodyDrag(hull);
        List<LiftingSurface> withV = new ArrayList<>(surfaces(w, hull));
        withV.addAll(surfaces(tail, hull));
        StabilityAnalysis s = StabilityAnalysis.of(b, drag, withV, FORWARD, UP, 25, RHO);
        assertTrue(s.pitchStable() && s.yawStable(), s.toString());
        StabilityAnalysis bare = StabilityAnalysis.of(b, drag, surfaces(w, hull), FORWARD, UP, 25, RHO);
        assertTrue(s.yawStiffness() > 2 * bare.yawStiffness() && s.pitchStiffness() > bare.pitchStiffness(), bare.toString());
        // como superficies moveis: puxar o manche move as duas juntas, o pedal move uma para cada lado
        Set<GridPos> solid = new HashSet<>(hull);
        solid.addAll(tail.keySet());
        List<ControlSurface> moving = WingBuilder.build(tail, solid).stream().map(x -> new ControlSurface(x, 0.25, 0.35, 2.0, 1.0e6)).toList();
        FlightAxes axes = new FlightAxes(FORWARD, UP);
        FlightControls pitch = new FlightControls(moving, null);
        pitch.update(new PilotInput(1, 0, 0), b, axes, AIR, 1.0);
        FlightControls yaw = new FlightControls(moving, null);
        yaw.update(new PilotInput(0, 0, 1), b, axes, AIR, 1.0);
        double[] p = pitch.deflections();
        double[] y = yaw.deflections();
        for (int i = 0; i < moving.size(); i++) {
            boolean left = moving.get(i).strip().surface().position().x() > 0.5;
            // todas sobem juntas com o manche; com o pedal, um lado sobe e o outro desce
            assertTrue(p[i] * p[0] > 0 && Math.abs(p[i]) > 0.05, java.util.Arrays.toString(p));
            boolean firstLeft = moving.get(0).strip().surface().position().x() > 0.5;
            assertTrue((left == firstLeft ? 1 : -1) * y[i] * y[0] > 0 && Math.abs(y[i]) > 0.05, java.util.Arrays.toString(y));
        }
    }

    @Test
    void sweptWingsLiftLessPerDegreeAndStallLater() {
        Map<GridPos, WingBlock> straight = new HashMap<>();
        Map<GridPos, WingBlock> swept = new HashMap<>();
        for (int x = 1; x <= 6; x++) {
            for (int c = 0; c < 2; c++) {
                straight.put(new GridPos(x, 1, 6 + c), new WingBlock(Face.UP, Face.SOUTH, true));
                straight.put(new GridPos(-x, 1, 6 + c), new WingBlock(Face.UP, Face.SOUTH, true));
                int back = (x - 1) / 2; // recua um bloco a cada dois
                swept.put(new GridPos(x, 1, 6 + c - back), new WingBlock(Face.UP, Face.SOUTH, true));
                swept.put(new GridPos(-x, 1, 6 + c - back), new WingBlock(Face.UP, Face.SOUTH, true));
            }
        }
        List<WingStrip> s = WingBuilder.build(swept, hull());
        List<WingStrip> r = WingBuilder.build(straight, hull());
        assertEquals(0.0, r.get(0).sweepRad(), 1e-9);
        assertEquals(Math.atan(0.5), s.get(0).sweepRad(), Math.toRadians(4));
        Airfoil a = s.get(0).surface().airfoil();
        Airfoil b = r.get(0).surface().airfoil();
        assertTrue(a.liftSlope() < 0.95 * b.liftSlope());
        assertTrue(a.stallAngleRad() > b.stallAngleRad());
        // as pontas ficam mais para tras: o centro de sustentacao recua
        double back = s.stream().mapToDouble(x -> x.surface().position().z() * x.surface().areaM2()).sum() / s.stream().mapToDouble(x -> x.surface().areaM2()).sum();
        double ahead = r.stream().mapToDouble(x -> x.surface().position().z() * x.surface().areaM2()).sum() / r.stream().mapToDouble(x -> x.surface().areaM2()).sum();
        assertTrue(back < ahead - 0.5);
    }

    @Test
    void stackedWingsGetInEachOthersWayUntilFarApart() {
        Map<GridPos, WingBlock> one = new HashMap<>();
        wing(one, 1, 6, 0, true);
        Map<GridPos, WingBlock> close = new HashMap<>(one);
        wing(close, 3, 6, 0, true);
        Map<GridPos, WingBlock> far = new HashMap<>(one);
        wing(far, 9, 6, 0, true);
        double single = WingBuilder.build(one, hull()).get(0).surface().airfoil().liftSlope();
        double near = WingBuilder.build(close, hull()).get(0).surface().airfoil().liftSlope();
        double apart = WingBuilder.build(far, hull()).get(0).surface().airfoil().liftSlope();
        assertTrue(near < 0.97 * single, near + " " + single);
        assertEquals(single, apart, 1e-9);
    }

    @Test
    void wingsCannotTiltPastAFin() {
        assertThrows(IllegalArgumentException.class, () -> new WingBlock(Face.UP, Face.SOUTH, false, Math.toRadians(70)));
        assertTrue(new WingBlock(Face.UP, Face.SOUTH, true, 0.3).mirrors(new WingBlock(Face.UP, Face.SOUTH, true, -0.3)));
        assertFalse(new WingBlock(Face.UP, Face.SOUTH, true, 0.3).mirrors(new WingBlock(Face.UP, Face.SOUTH, false, -0.3)));
    }
}
