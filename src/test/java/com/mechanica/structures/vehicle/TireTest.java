package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Pneus em cada terreno, com peso, depressa e gastos. */
class TireTest {
    private static final double G = 9.80665;
    private static final double DT = 0.05;
    private static final FlightAxes NORTH = new FlightAxes(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0));

    private static TerrainView ground(Terrain terrain) {
        CellShape solid = CellShape.solid(new Surface(0.6, 0.0, terrain));
        return new TerrainView() {
            @Override
            public boolean isLoaded(GridPos pos) {
                return true;
            }

            @Override
            public CellShape shape(GridPos pos) {
                return pos.y() < 0 ? solid : CellShape.EMPTY;
            }
        };
    }

    /** Carro de quatro rodas iguais, com a forca direto nelas. */
    private static final class Car {
        final Vehicle vehicle;
        final RigidBody body;
        final TerrainView terrain;

        Car(Tire tire, double kg, Terrain on) {
            List<Wheel> wheels = new ArrayList<>();
            for (int z : new int[] {-2, 2}) {
                for (int x : new int[] {-1, 1}) {
                    wheels.add(Wheel.of(new WheelSpec(tire, Suspension.NORMAL), new Vector3d(x, 0.4, z), z < 0 ? 1.0 : 0.0));
                }
            }
            vehicle = new Vehicle(new VehicleParts(List.of(), List.of(), null, null, null, wheels, List.of(DriveLine.direct(80_000, List.of(0, 1, 2, 3))), Set.of(), 80_000), NORTH);
            body = new RigidBody(MassProperties.box(kg, new Vector3d(), 2, 1, 5), BodyState.atRest(new Vector3d(0, 0.2 + tire.radius(), 0)));
            terrain = ground(on);
            vehicle.setRunning(true);
        }

        Car run(int forward, int brake, double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                vehicle.tick(body, new PilotKeys(forward, 0, brake), 1.0e9, AirState.still(0, 1), 0, terrain, DT);
                body.step(DT);
            }
            return this;
        }

        double speed() {
            return -body.velocity().z();
        }
    }

    private static Tire best(Terrain t) {
        return Arrays.stream(Tire.values()).max(Comparator.comparingDouble(x -> x.grip(t))).orElseThrow();
    }

    @Test
    void eachGroundHasItsTire() {
        assertEquals(Tire.SPORT, best(Terrain.ROAD));
        assertTrue(Set.of(Tire.REINFORCED, Tire.ARMORED).contains(best(Terrain.ROCK)));
        assertEquals(Tire.DEEP_TREAD, best(Terrain.MUD));
        assertEquals(Tire.FARM_WIDE, best(Terrain.SAND));
        for (Tire t : Tire.values()) { // a ordem esta gravada nos mundos
            assertEquals(t.ordinal() < 3, t.isPlain());
        }
    }

    /** O mesmo carro para bem antes na estrada com pneu esportivo, e bem depois na lama. */
    @Test
    void gripDecidesTheBrakingDistance() {
        double[] far = new double[3];
        Tire[] tires = {Tire.SPORT, Tire.HIGH_SPEED, Tire.SPORT};
        Terrain[] on = {Terrain.ROAD, Terrain.ROAD, Terrain.MUD};
        for (int i = 0; i < far.length; i++) {
            Car c = new Car(tires[i], 1200, on[i]).run(0, 0, 1);
            c.body.setVelocity(new Vector3d(0, 0, -20));
            double from = c.body.position().z();
            c.run(0, 1, 8);
            assertEquals(0.0, c.speed(), 0.05);
            far[i] = from - c.body.position().z();
        }
        assertTrue(far[0] < 0.95 * far[1] && far[2] > 1.5 * far[0], Arrays.toString(far));
    }

    /** Areia: estreito e carregado afunda; largo passa por cima. */
    @Test
    void wideTiresFloatOnSand() {
        double narrow = Tire.FARM_NARROW.rolling(Terrain.SAND, 3000 * G, 5);
        double wide = Tire.FARM_WIDE.rolling(Terrain.SAND, 3000 * G, 5);
        assertTrue(narrow > 1.4 * wide, narrow + " e " + wide);
        assertTrue(new Car(Tire.FARM_WIDE, 12_000, Terrain.SAND).run(1, 0, 20).speed() > 1.15 * new Car(Tire.FARM_NARROW, 12_000, Terrain.SAND).run(1, 0, 20).speed());
    }

    @Test
    void weightAndSpeedHaveLimits() {
        Tire t = Tire.ROAD;
        double kg = t.capacityKg() * G;
        assertEquals(t.rolling(Terrain.ROAD, 0.5 * kg, 10), t.rolling(Terrain.ROAD, kg, 10), 1.0e-12);
        assertTrue(t.rolling(Terrain.ROAD, 2 * kg, 10) > 2.5 * t.rolling(Terrain.ROAD, kg, 10));
        assertTrue(t.rolling(Terrain.ROAD, kg, 1.5 * t.topSpeed()) > 3 * t.rolling(Terrain.ROAD, kg, t.topSpeed()));
        assertTrue(t.grip(Terrain.ROAD, 0, 2 * kg) < 0.9 * t.grip(Terrain.ROAD, 0, kg));
        assertTrue(t.wear(Terrain.ROAD, 2 * kg, 10, 0) > 2.5 * t.wear(Terrain.ROAD, kg, 10, 0));
        assertEquals(0.5, t.grip(Terrain.ROAD, 1, kg) / t.grip(Terrain.ROAD, 0, kg), 1.0e-9);
    }

    /** Um pneu convencional carregado dura 120 km de estrada; pedra o come no dobro da pressa, e o industrial nem liga. */
    @Test
    void wearFollowsTheRoad() {
        double load = Tire.ROAD.capacityKg() * G;
        assertEquals(120_000.0, 20.0 / Tire.ROAD.wear(Terrain.ROAD, load, 20, 0), 1.0);
        assertEquals(60_000.0, 20.0 / Tire.ROAD.wear(Terrain.ROCK, load, 20, 0), 1.0);
        double heavy = Tire.REINFORCED.capacityKg() * G;
        assertEquals(Tire.REINFORCED.wear(Terrain.ROAD, heavy, 10, 0), Tire.REINFORCED.wear(Terrain.ROCK, heavy, 10, 0), 1.0e-15);
        assertEquals(0.0, Tire.PLAIN_LARGE.wear(Terrain.ROCK, 1.0e6, 30, 5));
    }

    /** No veiculo: andar gasta, parado nao, e o painel avisa quando esta careca. */
    @Test
    void drivingWearsTiresAndThePanelTells() {
        Car c = new Car(Tire.SPORT, 1200, Terrain.ROCK).run(0, 0, 2);
        double rest = c.vehicle.wear(0);
        assertEquals(0.0, rest, 1.0e-5);
        c.run(1, 0, 10);
        assertTrue(c.vehicle.wear(0) > 1.0e-3 && c.vehicle.wear(0) < 0.05, "gastou " + c.vehicle.wear(0));
        assertEquals(c.vehicle.wear(0), c.vehicle.instruments().tread(), 0.01);
        assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WORN_TIRES));
        c.vehicle.setWear(1, 0.9, 0.0, 0.0);
        c.run(1, 0, 0.1);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WORN_TIRES));
        assertTrue(Double.isNaN(new Car(Tire.PLAIN_SMALL, 1200, Terrain.DIRT).run(1, 0, 0.1).vehicle.instruments().tread()));
    }

    @Test
    void tooMuchWeightOnTheTiresIsShown() {
        assertFalse(new Car(Tire.ROAD, 5500, Terrain.DIRT).run(0, 0, 0.1).vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_TIRES));
        assertTrue(new Car(Tire.ROAD, 6500, Terrain.DIRT).run(0, 0, 0.1).vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_TIRES));
    }

    /** Nenhum pneu e melhor que outro em tudo: cada um tem para que servir. */
    @Test
    void noTireBeatsAnotherAtEverything() {
        for (Tire a : Tire.values()) {
            for (Tire b : Tire.values()) {
                if (a == b || a.isPlain() || b.isPlain() || a.diameter() != b.diameter()) {
                    continue;
                }
                boolean better = a.capacityKg() > b.capacityKg() || a.topSpeed() > b.topSpeed() || a.rolling() < b.rolling() || a.massKg() < b.massKg();
                for (Terrain t : Terrain.values()) {
                    better |= a.grip(t) > b.grip(t);
                }
                assertTrue(better, a + " nao tem nada melhor que " + b);
            }
        }
    }

    /** Todos andam retos e ficam de pe na terra. */
    @Test
    void everyTireRollsStraight() {
        for (Tire t : Tire.values()) {
            Car c = new Car(t, 4 * Math.min(1200, t.capacityKg()) + 4 * t.massKg() * 0.5, Terrain.DIRT).run(1, 0, 8);
            assertTrue(c.speed() > 5 && Math.abs(c.body.position().x()) < 0.2 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 12, t + ": " + c.vehicle.instruments());
        }
    }

    // ---------- chassi ----------

    /** Fileira de chassi com rodas nos eixos pedidos e carga espalhada. */
    private static FrameLoad beam(ChassisGrade grade, int length, double kgPerBlock, int rows, int... axles) {
        Map<GridPos, FrameLoad.Piece> pieces = new TreeMap<>();
        double kg = 0;
        double middle = 0;
        for (int z = 0; z < length; z++) {
            for (int y = 0; y < rows; y++) {
                pieces.put(new GridPos(0, y, z), new FrameLoad.Piece(kgPerBlock / rows, grade.strengthNm(false), grade.toughness()));
            }
            kg += kgPerBlock;
            middle += kgPerBlock * (z + 0.5);
        }
        List<Wheel> wheels = new ArrayList<>();
        for (int z : axles) {
            for (int x : new int[] {-1, 1}) {
                wheels.add(Wheel.of(WheelSpec.DEFAULT, new Vector3d(x + 0.5, 0, z + 0.5), 0));
            }
        }
        MassProperties mass = MassProperties.box(kg, new Vector3d(0.5, 0.5 * rows, middle / kg), 1, 1, length);
        return FrameLoad.of(pieces, wheels, WheelLoads.of(wheels, mass, NORTH), NORTH);
    }

    /** Contra a formula da viga: peso espalhado entre dois apoios faz P L / 8 no meio. */
    @Test
    void bendingMatchesTheBeamFormula() {
        FrameLoad f = beam(ChassisGrade.LIGHT, 21, 200, 1, 0, 20);
        double exact = 200 * G * 20 * 20 / 8.0 / ChassisGrade.LIGHT.strengthNm(false);
        assertEquals(1.0, f.ratio() / exact, 0.01);
        assertTrue(f.weakest().contains(new GridPos(0, 0, 10)), f.weakest().toString());
        assertEquals(1.0, 20 * 200 / 1000.0 / ChassisGrade.LIGHT.tons(20) / exact, 1.0e-9);
    }

    @Test
    void strongerTallerAndMoreAxlesHoldMore() {
        double light = beam(ChassisGrade.LIGHT, 13, 400, 1, 0, 12).ratio();
        assertEquals(light * ChassisGrade.LIGHT.strengthNm(false) / ChassisGrade.HEAVY.strengthNm(false), beam(ChassisGrade.HEAVY, 13, 400, 1, 0, 12).ratio(), 1.0e-9);
        assertTrue(beam(ChassisGrade.LIGHT, 13, 400, 2, 0, 12).ratio() < 0.3 * light);
        assertTrue(beam(ChassisGrade.LIGHT, 13, 400, 1, 0, 6, 12).ratio() < 0.6 * light);
        assertEquals(FrameLoad.NONE, beam(ChassisGrade.LIGHT, 1, 400, 1, 0));
    }

    /** Carga demais: anda arrastando, avisa e entorta; o reforcado demora muito mais. */
    @Test
    void anOverloadedFrameDragsAndGivesWay() {
        double[] seconds = new double[2];
        double[] speed = new double[2];
        for (int i = 0; i < 2; i++) {
            Car c = new Car(Tire.PLAIN_SMALL, 3000, Terrain.DIRT);
            c.vehicle.setFrame(new FrameLoad(2.0, Set.of(new GridPos(0, 0, 0)), i == 0 ? 1.0 : ChassisGrade.REINFORCED.toughness()), false);
            c.run(0, 0, 3);
            assertFalse(c.vehicle.frameGivesWay()); // parado aguenta
            while (!c.vehicle.frameGivesWay() && seconds[i] < 200) {
                c.run(1, 0, DT);
                seconds[i] += DT;
            }
            speed[i] = c.speed();
            assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_FRAME));
            assertEquals(2.0, c.vehicle.instruments().strain(), 1.0e-6);
        }
        assertTrue(seconds[0] > 5 && seconds[0] < 15 && seconds[1] > 4 * seconds[0] && seconds[1] < 200, Arrays.toString(seconds));
        Car fine = new Car(Tire.PLAIN_SMALL, 3000, Terrain.DIRT);
        fine.vehicle.setFrame(new FrameLoad(0.6, Set.of(new GridPos(0, 0, 0)), 1.0), false);
        fine.run(1, 0, 60);
        assertFalse(fine.vehicle.frameGivesWay());
        assertTrue(fine.speed() > speed[0]);
    }
}
