package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.mechanical.grid.Differential;
import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.Terrain;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.propulsion.AirState;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Freios com peso, calor e desgaste, e diferenciais com uma roda na lama. */
class BrakeTest {
    private static final double DT = 0.05;
    private static final FlightAxes NORTH = new FlightAxes(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0));

    /** @param left chao de x negativo */
    private static TerrainView ground(Terrain left, Terrain right) {
        return new TerrainView() {
            @Override
            public boolean isLoaded(GridPos pos) {
                return true;
            }

            @Override
            public CellShape shape(GridPos pos) {
                return pos.y() < 0 ? CellShape.solid(new Surface(0.6, 0.0, pos.x() < 0 ? left : right)) : CellShape.EMPTY;
            }
        };
    }

    private static final class Car {
        final Vehicle vehicle;
        final RigidBody body;
        final TerrainView terrain;

        Car(double kg, Brake brake, boolean parking, Differential between, double watts, TerrainView on) {
            List<Wheel> wheels = new ArrayList<>();
            for (int z : new int[] {-2, 2}) {
                for (int x : new int[] {-1, 1}) {
                    wheels.add(Wheel.of(new WheelSpec(Tire.PLAIN_SMALL, Suspension.NORMAL).with(brake, parking), new Vector3d(x, 0.4, z), z < 0 ? 1.0 : 0.0));
                }
            }
            List<DriveLine.Split> splits = between == null ? List.of() : List.of(new DriveLine.Split(between, List.of(0), List.of(1)));
            DriveLine line = new DriveLine(watts, 1.0e6, 60, List.of(2, 3), false, Map.of(), List.of(0.5, 0.5), splits, 0.0); // so atras
            vehicle = new Vehicle(new VehicleParts(List.of(), List.of(), null, null, null, wheels, List.of(line), Set.of(), watts), NORTH);
            body = new RigidBody(MassProperties.box(kg, new Vector3d(), 2, 1, 5), BodyState.atRest(new Vector3d(0, 0.2 + Tire.PLAIN_SMALL.radius(), 0)));
            terrain = on;
            vehicle.setRunning(true);
        }

        Car run(int forward, int side, int brake, double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                vehicle.tick(body, new PilotKeys(forward, side, brake), 1.0e9, AirState.still(0, 1), 0, terrain, DT);
                body.step(DT);
            }
            return this;
        }

        double speed() {
            return -body.velocity().z();
        }

        /** Metros ate parar a partir desta velocidade. */
        double stops(double from) {
            run(0, 0, 0, 0.5);
            body.setVelocity(new Vector3d(0, 0, -from));
            double z = body.position().z();
            run(0, 0, 1, 20);
            assertEquals(0.0, speed(), 0.05);
            return z - body.position().z();
        }
    }

    private static final TerrainView ROAD = ground(Terrain.ROAD, Terrain.ROAD);

    private static Car car(double kg, Brake brake) {
        return new Car(kg, brake, false, null, 80_000, ROAD);
    }

    /** Leve, qualquer freio para igual: quem manda e o pneu. Pesado, o freio certo para em bem menos chao. */
    @Test
    void heavyVehiclesNeedRealBrakes() {
        assertEquals(car(2000, null).stops(15), car(2000, Brake.INDUSTRIAL).stops(15), 0.3);
        double hub = car(36_000, null).stops(15);
        double mechanical = car(36_000, Brake.MECHANICAL).stops(15);
        double drum = car(36_000, Brake.DRUM).stops(15);
        assertTrue(hub > 1.2 * mechanical && mechanical > 1.3 * drum, hub + ", " + mechanical + ", " + drum);
    }

    @Test
    void heatFadesAndWindCools() {
        for (Brake b : Brake.values()) {
            assertTrue(Brake.newtons(b, Tire.PLAIN_SMALL, 0, 0, true) > Brake.newtons(b, Tire.PLAIN_SMALL, 1000, 0, true));
            assertTrue(Brake.newtons(b, Tire.PLAIN_SMALL, 0, 0, true) > Brake.newtons(b, Tire.PLAIN_SMALL, 0, 1, true));
        }
        double disc = Brake.heat(Brake.DISC, Tire.PLAIN_SMALL, 400, 0, 20, 30);
        double drum = Brake.heat(Brake.DRUM, Tire.PLAIN_SMALL, 400, 0, 20, 30);
        assertTrue(disc < 0.4 * drum, disc + " e " + drum);
        assertEquals(0.4, Brake.newtons(Brake.HYDRAULIC, Tire.PLAIN_SMALL, 0, 0, false) / Brake.newtons(Brake.HYDRAULIC, Tire.PLAIN_SMALL, 0, 0, true), 1.0e-9);
        assertEquals(0.0, Brake.wear(null, 1.0e9));
    }

    /** Frear de novo e de novo: o do cubo ferve e avisa, o tambor nem sente; esfriando, volta. */
    @Test
    void repeatedStopsCookSmallBrakes() {
        Car hub = car(8000, null);
        Car drum = car(8000, Brake.DRUM);
        for (Car c : List.of(hub, drum)) {
            for (int i = 0; i < 6; i++) {
                c.body.setVelocity(new Vector3d(0, 0, -25));
                c.run(0, 0, 1, 4);
            }
        }
        assertTrue(hub.vehicle.instruments().warnings().contains(VehicleState.Warning.HOT_BRAKES));
        assertFalse(drum.vehicle.instruments().warnings().contains(VehicleState.Warning.HOT_BRAKES));
        assertTrue(hub.vehicle.instruments().brakes() > 2 * drum.vehicle.instruments().brakes());
        assertTrue(drum.vehicle.brakeWear(0) > 0.0 && drum.vehicle.brakeWear(0) < 0.05 && hub.vehicle.brakeWear(0) == 0.0);
        hub.run(0, 0, 0, 500);
        assertFalse(hub.vehicle.instruments().warnings().contains(VehicleState.Warning.HOT_BRAKES));
    }

    /** Preso, ele nao anda nem acelerando; solto, anda. Sem a peca, a tecla nao faz nada. */
    @Test
    void theParkingBrakeHolds() {
        Car c = new Car(3000, null, true, null, 80_000, ROAD).run(0, 0, 0, 1);
        assertTrue(c.vehicle.togglePark() && c.vehicle.parked());
        c.run(1, 0, 0, 3);
        assertEquals(0.0, c.speed(), 0.02);
        assertTrue(c.vehicle.instruments().gears().parked());
        c.vehicle.togglePark();
        assertTrue(c.run(1, 0, 0, 3).speed() > 3.0);
        Car without = car(3000, null);
        assertFalse(without.vehicle.togglePark() || without.vehicle.parked());
    }

    /** Um lado na lama e outro na estrada, puxando com forca: o aberto patina, o bloqueado e o industrial puxam mais. */
    @Test
    void lockingTheDifferentialPullsOutOfTheMud() {
        TerrainView mud = ground(Terrain.MUD, Terrain.ROAD);
        double[] far = new double[4];
        Differential[] kinds = {Differential.OPEN, Differential.LOCKABLE, Differential.LOCKABLE, Differential.INDUSTRIAL};
        for (int i = 0; i < 4; i++) {
            Car c = new Car(3000, null, false, kinds[i], 400_000, mud).run(0, 0, 0, 1);
            if (i == 2) {
                assertTrue(c.vehicle.toggleLock() && c.vehicle.locked());
            } else if (i == 0) {
                assertFalse(c.vehicle.toggleLock());
            }
            far[i] = c.run(1, 0, 0, 1).speed();
        }
        assertEquals(far[0], far[1], 1.0e-6);
        assertTrue(far[2] > 1.1 * far[0] && far[3] > 1.1 * far[0], java.util.Arrays.toString(far));
    }

    /** Na curva, livre fecha mais; preso abre a curva e gasta pneu. */
    @Test
    void aLockedAxleTurnsWide() {
        Car open = new Car(2000, null, false, Differential.LOCKABLE, 60_000, ROAD).run(1, 0, 0, 1);
        Car locked = new Car(2000, null, false, Differential.LOCKABLE, 60_000, ROAD).run(1, 0, 0, 1);
        locked.vehicle.toggleLock();
        open.run(1, 1, 0, 1);
        locked.run(1, 1, 0, 1);
        assertTrue(open.vehicle.steering() > 1.3 * locked.vehicle.steering(), open.vehicle.steering() + " e " + locked.vehicle.steering());
    }

    /** Roda no ar: o aberto perde tudo, o industrial ainda puxa um pouco com a outra, e a conta nunca passa da forca pedida. */
    @Test
    void sharesFollowTheGrip() {
        double[] grips = {0, 10_000};
        for (Differential kind : new Differential[] {Differential.OPEN, Differential.LOCKABLE, Differential.INDUSTRIAL}) {
            DriveLine line = new DriveLine(1, 1, 1, List.of(0, 1), false, Map.of(), List.of(0.5, 0.5), List.of(new DriveLine.Split(kind, List.of(0), List.of(1))), 0);
            double[] push = new double[2];
            Traction.share(line, -8000, grips, true, push);
            assertEquals(0.0, push[0], 1.0e-9);
            assertEquals(kind == Differential.OPEN ? 0.0 : kind == Differential.LOCKABLE ? -8000 : -2500, push[1], 1.0e-9, kind.name());
        }
        DriveLine both = new DriveLine(1, 1, 1, List.of(0, 1, 2, 3), false, Map.of(), List.of(0.15, 0.15, 0.35, 0.35),
                List.of(new DriveLine.Split(Differential.DISTRIBUTOR, List.of(0, 1), List.of(2, 3)), new DriveLine.Split(Differential.OPEN, List.of(0), List.of(1)), new DriveLine.Split(Differential.OPEN, List.of(2), List.of(3))), 0);
        double[] push = new double[4];
        Traction.share(both, 10_000, new double[] {0, 9000, 9000, 9000}, false, push); // a frente nao puxa: tudo vai para tras
        assertEquals(0.0, push[0] + push[1], 1.0e-9);
        assertEquals(10_000, push[2] + push[3], 1.0e-9);
    }
}
