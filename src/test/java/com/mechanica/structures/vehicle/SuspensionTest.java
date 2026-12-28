package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CellBox;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Molas, amortecedores e arquiteturas de suspensao num carro de quatro rodas ou mais. */
class SuspensionTest {
    private static final double DT = 0.05;
    private static final FlightAxes NORTH = new FlightAxes(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0));
    private static final Predicate<GridPos> FLAT = p -> p.y() < 0;

    private static final CellShape BUMP = CellShape.partial(List.of(new CellBox(0, 0, 0, 1, 0.25, 1)), Surface.DEFAULT);

    private static final class Car {
        final Vehicle vehicle;
        final RigidBody body;
        final TerrainView terrain;
        /** Uma lombada a cada sete blocos. */
        boolean bumps;

        Car(Rig rig, double kg, Predicate<GridPos> solid, int compressors, int... axles) {
            List<Wheel> wheels = new ArrayList<>();
            for (int z : axles) {
                for (int x : new int[] {-2, 2}) {
                    double steer = z < 0 && rig.kind().steers() ? rig.kind().steer() : 0.0;
                    wheels.add(Wheel.of(new WheelSpec(Tire.PLAIN_SMALL, rig), new Vector3d(x, 0.0, z), steer));
                }
            }
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < wheels.size(); i++) {
                all.add(i);
            }
            vehicle = new Vehicle(new VehicleParts(List.of(), List.of(), List.of(), 0, compressors, List.of(), null, null, null, wheels, List.of(), List.of(), List.of(),
                    DriveSet.fixed(List.of(DriveLine.direct(80_000, all))), List.of(), Set.of(), 80_000), NORTH);
            body = new RigidBody(MassProperties.box(kg, new Vector3d(), 3, 1, 5), BodyState.atRest(new Vector3d(0, 1.15, 0)));
            terrain = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    return solid.test(pos) ? CellShape.FULL : bumps && pos.y() == 0 && Math.floorMod(pos.z(), 7) == 0 ? BUMP : CellShape.EMPTY;
                }
            };
            vehicle.setRunning(true);
        }

        Car run(int forward, int side, double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                step(forward, side, 0);
            }
            return this;
        }

        void step(int forward, int side, int brake) {
            vehicle.tick(body, new PilotKeys(forward, side, brake), 1.0e9, AirState.still(0, 1), 0, terrain, DT);
            body.step(DT);
        }

        double height() {
            return body.position().y();
        }

        /** Quanto ele ainda sobe e desce, de {@code from} a {@code to} segundos depois de um empurrao para baixo. */
        double bounce(double from, double to) {
            body.setVelocity(new Vector3d(0, -1.2, 0));
            double low = Double.POSITIVE_INFINITY;
            double high = Double.NEGATIVE_INFINITY;
            for (double t = 0; t < to; t += DT) {
                step(0, 0, 0);
                if (t >= from) {
                    low = Math.min(low, height());
                    high = Math.max(high, height());
                }
            }
            return high - low;
        }

        Set<VehicleState.Warning> warnings() {
            return vehicle.instruments().warnings();
        }
    }

    private static Rig rig(SuspensionKind kind, Spring spring, Damper damper) {
        return new Rig(kind, spring, damper, 1);
    }

    private static Car car(Rig rig, double kg) {
        return new Car(rig, kg, FLAT, 0, -2, 2);
    }

    /** Toda combinacao que encaixa fica de pe, nivelada, e anda reta. */
    @Test
    void everyFitStandsAndDrives() {
        for (SuspensionKind kind : SuspensionKind.values()) {
            if (kind == SuspensionKind.AIR || kind == SuspensionKind.ARTICULATED) {
                continue;
            }
            for (Spring s : kind.springs()) {
                Car c = car(rig(kind, s, Damper.REINFORCED), 4 * 0.7 * s.capacityKg() * kind.strength()).run(0, 0, 4);
                assertEquals(1.1 + kind.drop(), c.height(), 0.06, kind + " " + s);
                c.run(1, 0, 6);
                assertTrue(Math.abs(c.body.position().x()) < 0.1 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 10 && -c.body.velocity().z() > 0.5, kind + " " + s + ": " + c.vehicle.instruments());
                assertFalse(c.warnings().contains(VehicleState.Warning.WEAK_SPRINGS));
            }
        }
        assertThrows(IllegalArgumentException.class, () -> rig(SuspensionKind.LEAF, Spring.LIGHT_COIL, null));
    }

    /** Sem amortecedor ele fica pulando; com um, para. Pequeno demais para o peso, quase nao ajuda. */
    @Test
    void dampersStopTheBounce() {
        double bare = car(rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, null), 6000).run(0, 0, 4).bounce(1.5, 3);
        double good = car(rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.REINFORCED), 6000).run(0, 0, 4).bounce(1.5, 3);
        double weak = car(rig(SuspensionKind.INDEPENDENT, Spring.HIGH_STRENGTH_COIL, Damper.CONVENTIONAL), 20_000).run(0, 0, 4).bounce(1.0, 3);
        double fit = car(rig(SuspensionKind.INDEPENDENT, Spring.HIGH_STRENGTH_COIL, Damper.REINFORCED), 20_000).run(0, 0, 4).bounce(1.0, 3);
        assertTrue(bare > 0.03 && good < 0.2 * bare, bare + " e " + good);
        assertTrue(weak > 1.5 * fit, weak + " e " + fit);
        // o feixe de molas segura parte do balanco sozinho
        assertTrue(car(rig(SuspensionKind.LEAF, Spring.LEAF_PACK, null), 24_000).run(0, 0, 4).bounce(1.5, 3) < 0.6 * bare);
    }

    @Test
    void theAdjustableDamperHasThreeSettings() {
        double[] left = new double[3];
        for (int i = 0; i < 3; i++) {
            left[i] = car(new Rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.ADJUSTABLE, i), 6000).run(0, 0, 4).bounce(0.6, 2.5);
        }
        assertTrue(left[0] > left[1] && left[1] >= left[2], Arrays.toString(left));
    }

    /** Peso demais: afunda ate o batente e avisa. A progressiva aguenta o dobro do que diz. */
    @Test
    void anOverloadedSpringHitsTheStop() {
        Car fine = car(rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.REINFORCED), 8000).run(0, 0, 4);
        Car heavy = car(rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.REINFORCED), 16_000).run(0, 0, 4);
        assertTrue(fine.height() - heavy.height() > 0.15 && heavy.height() > 0.5, fine.height() + " e " + heavy.height());
        assertTrue(heavy.warnings().contains(VehicleState.Warning.WEAK_SPRINGS) && heavy.vehicle.instruments().springs() > 1.5);
        assertFalse(car(rig(SuspensionKind.INDEPENDENT, Spring.PROGRESSIVE_COIL, Damper.REINFORCED), 13_000).run(0, 0, 4).warnings().contains(VehicleState.Warning.WEAK_SPRINGS));
        assertEquals(VehicleBuilder.Advice.WEAK_SPRINGS, heavy.vehicle.suspensionAdvice(heavy.body.mass()));
        Car none = car(rig(SuspensionKind.INDEPENDENT, null, null), 3000).run(0, 0, 2);
        assertTrue(none.warnings().contains(VehicleState.Warning.NO_SPRING));
        assertEquals(VehicleBuilder.Advice.NO_SPRING, none.vehicle.suspensionAdvice(none.body.mass()));
    }

    /** O eixo rigido perde aderencia quando uma roda sobe e a outra nao; a independente, nao. */
    @Test
    void aSolidAxleLosesGripOnUnevenGround() {
        List<Wheel> wheels = List.of(Wheel.of(new WheelSpec(Tire.PLAIN_SMALL, rig(SuspensionKind.RIGID, Spring.REINFORCED_COIL, null)), new Vector3d(-2, 0, 0), 0),
                Wheel.of(new WheelSpec(Tire.PLAIN_SMALL, rig(SuspensionKind.RIGID, Spring.REINFORCED_COIL, null)), new Vector3d(2, 0, 0), 0));
        double[] left = new double[2];
        for (int i = 0; i < 2; i++) {
            SuspensionKind kind = i == 0 ? SuspensionKind.RIGID : SuspensionKind.INDEPENDENT;
            List<Wheel> some = new ArrayList<>();
            for (Wheel w : wheels) {
                some.add(Wheel.of(new WheelSpec(Tire.PLAIN_SMALL, rig(kind, Spring.REINFORCED_COIL, null)), w.mount(), 0));
            }
            WheelState[] now = {new WheelState(), new WheelState()};
            RigidBody body = new RigidBody(MassProperties.box(2000, new Vector3d(), 3, 1, 5), BodyState.atRest(new Vector3d(0, 1.1, 0)));
            TerrainView curb = new TerrainView() {
                @Override
                public boolean isLoaded(GridPos pos) {
                    return true;
                }

                @Override
                public CellShape shape(GridPos pos) {
                    return pos.y() < 0 ? CellShape.FULL : pos.y() == 0 && pos.x() > 0 ? BUMP : CellShape.EMPTY;
                }
            };
            Wheel.Touch[] touches = {some.get(0).touch(body, curb, NORTH, 0), some.get(1).touch(body, curb, NORTH, 0)};
            new RidePairs(some, NORTH).settle(touches, now, body, NORTH);
            left[i] = now[1].upright;
        }
        assertEquals(1.0 - 0.9 * 0.25, left[0], 0.01);
        assertEquals(1.0, left[1], 1.0e-9);
        assertTrue(SuspensionKind.RIGID.strength() > SuspensionKind.INDEPENDENT.strength());
    }

    /** Lombadas de um quarto de bloco: com balancas o caminhao balanca bem menos do que com cada roda por si. */
    @Test
    void theBogieRidesOverBumps() {
        double[] shaken = new double[2];
        for (int i = 0; i < 2; i++) {
            SuspensionKind kind = i == 0 ? SuspensionKind.ARTICULATED : SuspensionKind.INDEPENDENT;
            Car c = new Car(rig(kind, Spring.HIGH_STRENGTH_COIL, Damper.REINFORCED), 16_000, FLAT, 0, -4, -2, 2, 4).run(0, 0, 3);
            assertFalse(c.warnings().contains(VehicleState.Warning.LONE_BOGIE));
            c.bumps = true;
            c.run(1, 0, 4);
            for (double t = 0; t < 8; t += DT) {
                c.step(1, 0, 0);
                shaken[i] += Math.pow(c.vehicle.instruments().pitchDegrees(), 2);
            }
        }
        assertTrue(shaken[0] < 0.7 * shaken[1], Arrays.toString(shaken));
        assertTrue(new Car(rig(SuspensionKind.ARTICULATED, Spring.HIGH_STRENGTH_COIL, null), 8000, FLAT, 0, -4, 4).run(0, 0, 0.2).warnings().contains(VehicleState.Warning.LONE_BOGIE));
    }

    /** A ar: sem compressor fica no batente; com um, enche, fica na mesma altura com qualquer peso, e sobe e desce pela tecla. */
    @Test
    void airKeepsTheHeightYouChoose() {
        Rig air = rig(SuspensionKind.AIR, null, Damper.INDUSTRIAL);
        Car flat = new Car(air, 8000, FLAT, 0, -2, 2).run(0, 0, 10);
        assertTrue(flat.warnings().contains(VehicleState.Warning.NO_PRESSURE));
        assertEquals(VehicleBuilder.Advice.NO_COMPRESSOR, flat.vehicle.suspensionAdvice(flat.body.mass()));
        double[] height = new double[2];
        for (int i = 0; i < 2; i++) {
            Car c = new Car(air, i == 0 ? 8000 : 40_000, FLAT, 1, -2, 2).run(0, 0, 25);
            assertEquals(1.0, c.vehicle.instruments().air(), 0.2);
            height[i] = c.height();
            assertTrue(c.vehicle.nextRide());
            c.run(0, 0, 10);
            assertEquals(0.2, c.height() - height[i], 0.04, "alta");
            assertEquals(1.0, c.vehicle.instruments().ride());
            c.vehicle.nextRide();
            c.run(0, 0, 10);
            assertEquals(-0.2, c.height() - height[i], 0.04, "baixa");
        }
        assertEquals(height[0], height[1], 0.03);
        assertTrue(height[0] - flat.height() > 0.15, height[0] + " e " + flat.height());
        assertFalse(car(rig(SuspensionKind.LEAF, Spring.LEAF_PACK, null), 8000).vehicle.nextRide());
    }

    /** A dianteira fecha mais a curva, e a traseira nao vira. */
    @Test
    void theFrontOneTurnsTighter() {
        double[] turned = new double[2];
        for (int i = 0; i < 2; i++) {
            Car c = car(rig(i == 0 ? SuspensionKind.INDEPENDENT : SuspensionKind.FRONT, Spring.REINFORCED_COIL, Damper.REINFORCED), 5000).run(1, 0, 1).run(1, 1, 2);
            double h = c.vehicle.instruments().headingDegrees();
            turned[i] = h > 180 ? 360 - h : h;
        }
        assertTrue(turned[1] > 1.12 * turned[0], Arrays.toString(turned));
        assertFalse(SuspensionKind.REAR.steers());
    }

    /** Gasta com o balanco, e muito mais com peso demais; gasta, segura menos. */
    @Test
    void partsWearOut() {
        assertEquals(0.0, Spring.REINFORCED_COIL.wear(2000, 0.0));
        assertTrue(Spring.REINFORCED_COIL.wear(4400, 0.3) > 8 * Spring.REINFORCED_COIL.wear(2200, 0.3));
        assertEquals(0.5, Spring.REINFORCED_COIL.holds(1.0) / Spring.REINFORCED_COIL.holds(0.0), 1.0e-9);
        assertEquals(0.15, Damper.CONVENTIONAL.ratio(1, 1000, 1.0) / Damper.CONVENTIONAL.ratio(1, 1000, 0.0), 1.0e-9);
        Car c = car(rig(SuspensionKind.INDEPENDENT, Spring.REINFORCED_COIL, Damper.CONVENTIONAL), 8000).run(0, 0, 4);
        double rest = c.vehicle.springWear(0);
        c.run(0, 0, 5);
        assertEquals(rest, c.vehicle.springWear(0), 1.0e-9); // parado nao gasta
        c.bounce(0, 2);
        assertTrue(c.vehicle.springWear(0) > rest && c.vehicle.damperWear(0) > 0);
        c.vehicle.setWear(0, 0, 0.9, 0);
        c.run(0, 0, 0.1);
        assertTrue(c.warnings().contains(VehicleState.Warning.WORN_SUSPENSION));
    }
}
