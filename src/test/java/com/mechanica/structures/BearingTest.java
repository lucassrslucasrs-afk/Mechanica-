package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.bearing.Hinge;
import com.mechanica.structures.bearing.Slide;
import com.mechanica.structures.bearing.Swing;
import com.mechanica.structures.bearing.Travel;
import com.mechanica.structures.bearing.WormGear;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.selection.GridPos;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class BearingTest {
    private static final double DT = 0.05;
    private static final double QUARTER = Math.PI / 2;
    private static final Hinge DOOR = new Hinge(new GridPos(10, 64, -5), Face.UP);
    private static final Hinge BRIDGE = new Hinge(new GridPos(10, 64, -5), Face.EAST);

    /** Fila de blocos de 100 kg a partir do bloco preso, ao longo de um eixo. */
    private static MassProperties row(int x, int y, int z, int length) {
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        for (int i = 0; i < length; i++) {
            m.addBlock(100, i * x + 0.5, i * y + 0.5, i * z + 0.5);
        }
        return m.build();
    }

    private static double turn(Swing s, double omega, Travel travel, int ticks) {
        for (int i = 0; i < ticks; i++) {
            s.moveTo(s.next(omega, travel.limit(), DT));
        }
        return s.value();
    }

    @Test
    void startsExactlyWhereTheBlocksWere() {
        MassProperties mass = row(1, 0, 0, 4);
        for (Hinge h : new Hinge[] {DOOR, BRIDGE}) {
            RigidBody b = new RigidBody(mass, h.pose(mass.center(), 0, 0));
            GridPos o = h.origin();
            assertEquals(0, b.toWorld(new Vector3d(), new Vector3d()).distance(new Vector3d(o.x(), o.y(), o.z())), 1e-12);
        }
        assertEquals(new GridPos(10, 65, -5), DOOR.origin());
        assertEquals(new GridPos(11, 64, -5), BRIDGE.origin());
    }

    @Test
    void theHeldBlockTurnsInPlaceAndTheVelocityMatchesThePath() {
        MassProperties mass = row(0, 0, 1, 5);
        for (Hinge h : new Hinge[] {DOOR, BRIDGE}) {
            RigidBody b = new RigidBody(mass, h.pose(mass.center(), 1.1, 0.7));
            Vector3d held = b.toWorld(new Vector3d(0.5, 0.5, 0.5), new Vector3d());
            GridPos o = h.origin();
            assertEquals(0, held.distance(new Vector3d(o.x() + 0.5, o.y() + 0.5, o.z() + 0.5)), 1e-12);
            assertEquals(0, b.velocityAt(held, new Vector3d()).length(), 1e-12);
            double small = 1e-6;
            BodyState after = h.pose(mass.center(), 1.1 + 0.7 * small, 0.7);
            Vector3d moved = new Vector3d(after.position()).sub(b.position()).mul(1 / small);
            assertEquals(0, moved.distance(new Vector3d(b.velocity())), 1e-4);
        }
    }

    @Test
    void restsWhereBlocksFitTheGrid() {
        assertEquals(QUARTER, DOOR.rest(1.2), 1e-12);
        assertEquals(-Math.PI, DOOR.rest(-3.0), 1e-12);
        assertEquals(0, BRIDGE.rest(1.2), 1e-12); // em pe, so como foi montada
        MassProperties mass = row(1, 0, 0, 4);
        RigidBody b = new RigidBody(mass, DOOR.pose(mass.center(), QUARTER, 0));
        StructureBody.Alignment fit = StructureBody.align(b);
        assertEquals(QuarterTurn.COUNTERCLOCKWISE, fit.turn());
        assertEquals(DOOR.origin(), fit.origin());
        assertEquals(0, fit.angleErrorRad(), 1e-6);
    }

    @Test
    void travelStopsAtBothEnds() {
        Swing s = new Swing(DOOR, 0, 0);
        assertEquals(QUARTER, turn(s, 1, Travel.QUARTER, 200), 1e-12);
        assertEquals(0, turn(s, -1, Travel.QUARTER, 200), 1e-12); // fecha e para no batente
        assertEquals(QUARTER, turn(s, 1, Travel.QUARTER, 200), 1e-12);
        Swing other = new Swing(DOOR, 0, 0);
        assertEquals(-Math.PI, turn(other, -1, Travel.HALF, 200), 1e-12);
        assertEquals(0, turn(other, 1, Travel.HALF, 200), 1e-12);
    }

    @Test
    void freeTravelNeverLosesPrecision() {
        Swing s = new Swing(DOOR, 0, 0);
        double angle = turn(s, 0.75, Travel.FREE, 100_000);
        assertTrue(Math.abs(angle) <= 2 * Math.PI);
        assertEquals(Math.cos(0.75 * DT * 100_000), Math.cos(angle), 1e-6);
        // um curso menor que onde ela esta nao a faz saltar
        Swing far = new Swing(DOOR, 3, 1);
        assertEquals(3, far.next(1, Travel.QUARTER.limit(), DT), 1e-12);
        assertEquals(3 - DT, far.next(-1, Travel.QUARTER.limit(), DT), 1e-12);
    }

    @Test
    void homingTakesTheShortWay() {
        Swing s = new Swing(BRIDGE, 0, 0);
        turn(s, 1, Travel.FREE, 100); // 5 rad
        assertFalse(s.atRest());
        s.setHoming(true);
        double before = s.value();
        assertTrue(Math.abs(s.next(0, Travel.FREE.limit(), DT)) > Math.abs(before) || s.next(0, Travel.FREE.limit(), DT) > before);
        turn(s, 0, Travel.FREE, 40);
        assertTrue(s.atRest());
        assertEquals(1, Math.cos(s.value()), 1e-12);
    }

    @Test
    void weightOnlyPullsWhenTheAxisLies() {
        MassProperties deck = row(0, 0, 1, 5); // 500 kg, centro a 2 m
        assertEquals(0, DOOR.weightTorque(deck, 0.4), 1e-9);
        double lying = BRIDGE.weightTorque(deck, 0);
        assertEquals(500 * 9.80665 * 2, Math.abs(lying), 1e-6);
        assertEquals(0, BRIDGE.weightTorque(deck, QUARTER), 1e-6); // em pe, o peso cai no eixo
        // erguer custa; descer, nao
        double up = -Math.signum(lying);
        double lift = WormGear.shaftTorque(500, lying, up);
        assertTrue(lift > 10 * WormGear.shaftTorque(500, lying, -up));
        assertEquals(lift, WormGear.shaftTorque(500, lying, 0), 1e-9);
        // o eixo faz mais trabalho do que o peso ganha
        assertTrue(lift * WormGear.RATIO > Math.abs(lying));
        // contrapeso do outro lado: quase nada
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        for (int i = -4; i <= 4; i++) {
            m.addBlock(100, 0.5, 0.5, i + 0.5);
        }
        assertEquals(0, BRIDGE.weightTorque(m.build(), 0.3), 1e-6);
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Swing(null, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Swing(DOOR, Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> new Swing(DOOR, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> new Hinge(null, Face.UP));
    }

    // ---------- pistao ----------

    private static final GridPos PISTON = new GridPos(4, 70, 9);

    private static double push(Slide s, double shaftOmega, double limit, int ticks) {
        for (int i = 0; i < ticks; i++) {
            s.moveTo(s.next(s.speed(shaftOmega), limit, DT));
        }
        return s.value();
    }

    @Test
    void thePistonExtendsWhicheverWayTheShaftTurnsFirst() {
        MassProperties mass = row(1, 0, 0, 3);
        for (int way : new int[] {-1, 1}) {
            Slide s = new Slide(PISTON, Face.NORTH, 0, 0);
            assertEquals(4 * way, push(s, 30 * way, 4, 400), 1e-12);
            Vector3d corner = new RigidBody(mass, s.pose(mass.center(), s.value(), 0)).toWorld(new Vector3d(), new Vector3d());
            assertEquals(0, corner.distance(new Vector3d(4, 70, 8 - 4)), 1e-12); // encostado, mais quatro para o norte
            assertEquals(0, push(s, -30 * way, 4, 400), 1e-12); // e recolhe
        }
    }

    @Test
    void thePistonsVelocityMatchesThePath() {
        MassProperties mass = row(1, 0, 0, 3);
        Slide out = new Slide(PISTON, Face.UP, -2, -1);
        assertEquals(1.5, out.pose(mass.center(), -2, -1.5).velocity().y(), 1e-12); // cresce para o lado negativo: sobe
        assertEquals(-1.5, out.pose(mass.center(), -2, 1.5).velocity().y(), 1e-12);
        assertEquals(1.5, new Slide(PISTON, Face.UP, 0, 0).pose(mass.center(), 0, -1.5).velocity().y(), 1e-12);
        assertEquals(Slide.PITCH * 5, out.speed(5 * 2 * Math.PI), 1e-12);
    }

    @Test
    void thePistonSettlesOnTheNearestBlock() {
        Slide s = new Slide(PISTON, Face.EAST, 2.4, 1);
        s.setHoming(true);
        push(s, 0, 8, 20);
        assertTrue(s.atRest());
        assertEquals(2, s.value(), 0);
    }

    @Test
    void onlyLiftingIsHeavy() {
        MassProperties load = row(1, 0, 0, 10); // 1000 kg
        for (int side : new int[] {-1, 1}) {
            Slide up = new Slide(PISTON, Face.UP, side, side);
            Slide down = new Slide(PISTON, Face.DOWN, side, side);
            Slide level = new Slide(PISTON, Face.EAST, side, side);
            double lift = up.shaftTorque(load, side, false);
            assertTrue(lift > 10 * up.shaftTorque(load, -side, false));
            assertEquals(lift, down.shaftTorque(load, -side, false), 1e-9); // puxar de volta para cima
            assertEquals(up.shaftTorque(load, -side, false), level.shaftTorque(load, side, false), 1e-9);
            assertEquals(lift, up.shaftTorque(load, 0, false), 1e-9);
            assertTrue(up.shaftTorque(load, 0, true) < 0.1 * lift); // no fim do curso o eixo escorrega
            // o eixo gasta mais do que o peso ganha
            assertTrue(lift * 2 * Math.PI > 1000 * 9.80665 * Slide.PITCH);
        }
    }
}
