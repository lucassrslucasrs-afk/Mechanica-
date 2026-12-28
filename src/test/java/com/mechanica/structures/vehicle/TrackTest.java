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
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Esteiras: a forca se espalha por todas as rodas, a curva vem da diferenca entre os lados, e cada modelo serve para uma coisa. */
class TrackTest {
    private static final double DT = 0.05;
    private static final FlightAxes NORTH = new FlightAxes(new Vector3d(0, 0, -1), new Vector3d(0, 1, 0));

    private static TerrainView ground(Terrain kind, Predicate<GridPos> solid) {
        return new TerrainView() {
            @Override
            public boolean isLoaded(GridPos pos) {
                return true;
            }

            @Override
            public CellShape shape(GridPos pos) {
                return solid.test(pos) ? CellShape.solid(new Surface(0.6, 0.0, kind)) : CellShape.EMPTY;
            }
        };
    }

    private static TerrainView flat(Terrain kind) {
        return ground(kind, p -> p.y() < 0);
    }

    /** Dois lados, cada um com a motriz atras. */
    private static final class Crawler {
        final Vehicle vehicle;
        final RigidBody body;
        final TerrainView terrain;
        double turned;

        /** @param between diferencial entre as motrizes; nulo com {@code apart} = um motor por lado, e sem = um eixo so */
        Crawler(Tire belt, int length, double kg, Differential between, boolean apart, boolean tense, TerrainView on) {
            List<Wheel> wheels = new ArrayList<>();
            List<TrackRow> rows = new ArrayList<>();
            for (double x : new double[] {-1.5, 1.5}) {
                int first = wheels.size();
                for (int i = 0; i < length; i++) {
                    TrackRole role = i == 0 ? TrackRole.SPROCKET : i == length - 1 ? TrackRole.TENSIONER : TrackRole.ROLLER;
                    wheels.add(Wheel.of(new WheelSpec(role, belt), new Vector3d(x, 0.4, 0.5 * (length - 1) - i), 0.0));
                }
                rows.add(new TrackRow(IntStream.range(first, first + length).boxed().toList(), tense, true, true, x));
            }
            double watts = 400_000;
            List<DriveLine> lines = apart ? List.of(new DriveLine(watts / 2, 1.0e6, 20, List.of(0), false, Map.of()), new DriveLine(watts / 2, 1.0e6, 20, List.of(length), false, Map.of()))
                    : List.of(new DriveLine(watts, 1.0e6, 20, List.of(0, length), false, Map.of(), List.of(0.5, 0.5),
                            between == null ? List.of() : List.of(new DriveLine.Split(between, List.of(0), List.of(1))), 0.0));
            vehicle = new Vehicle(new VehicleParts(List.of(), List.of(), List.of(), 0, 0, List.of(), null, null, null, wheels, List.of(), List.of(), List.of(), DriveSet.fixed(lines), rows, Set.of(), watts), NORTH);
            body = new RigidBody(MassProperties.box(kg, new Vector3d(), 4, 1, length), BodyState.atRest(new Vector3d(0, 0.2 + belt.radius(), 0.3)));
            terrain = on;
            vehicle.setRunning(true);
            run(0, 0, 1);
        }

        Crawler run(int forward, int side, double seconds) {
            for (int i = 0; i < Math.round(seconds / DT); i++) {
                vehicle.tick(body, new PilotKeys(forward, side, 0), 1.0e9, AirState.still(0, 1), 0, terrain, DT);
                body.step(DT);
                turned -= body.angularVelocity().y() * DT; // positivo = direita
            }
            return this;
        }

        double moved() {
            return Math.hypot(body.position().x(), body.position().z() - 0.3);
        }

        double speed() {
            return body.velocity().length();
        }
    }

    private static Crawler of(Differential between, boolean apart) {
        return new Crawler(Tire.STEEL_TRACK, 5, 20_000, between, apart, true, flat(Terrain.DIRT));
    }

    @Test
    void itDrivesStraight() {
        for (Tire belt : Tire.TRACKS) {
            Crawler c = new Crawler(belt, 5, 0.5 * belt.capacityKg() * 7, Differential.TRACK, false, true, flat(Terrain.DIRT)).run(1, 0, 5);
            assertTrue(c.speed() > 2.0, belt + ": " + c.speed());
            assertEquals(0.0, c.turned, 0.02, belt.name());
            assertEquals(0.0, c.body.position().x(), 0.2);
        }
    }

    /** O diferencial para esteiras, ou um motor de cada lado, gira no lugar, para o lado que se pede. */
    @Test
    void crossDriveTurnsOnTheSpot() {
        for (boolean apart : new boolean[] {false, true}) {
            for (int side : new int[] {-1, 1}) {
                Crawler c = of(Differential.TRACK, apart).run(0, side, 3);
                assertEquals(TrackRow.Steering.CROSS, c.vehicle.trackSteering());
                assertTrue(side * c.turned > 1.2 && side * c.turned < 3.0, "virou " + c.turned);
                assertTrue(c.moved() < 0.5, "andou " + c.moved());
                double left = c.vehicle.rolling(0, 0.0);
                assertTrue(side * left > 0.5 && Math.abs(left + c.vehicle.rolling(5, 0.0)) < 1.0e-9, "" + left);
                c.run(0, 0, 1.5);
                assertEquals(0.0, c.body.angularVelocity().y(), 0.02);
            }
        }
    }

    /** Com outro diferencial, freia a de dentro: so vira andando. Presas no mesmo eixo, nao viram. */
    @Test
    void otherDrivesTurnByBrakingOrNotAtAll() {
        Crawler still = of(Differential.OPEN, false).run(0, 1, 2);
        assertEquals(TrackRow.Steering.BRAKE, still.vehicle.trackSteering());
        assertEquals(0.0, still.turned, 0.02);
        Crawler moving = of(Differential.OPEN, false).run(1, 0, 2).run(1, 1, 3);
        assertTrue(moving.turned > 0.5, "virou " + moving.turned);
        Crawler stiff = of(null, false).run(1, 0, 2).run(1, 1, 3);
        assertEquals(TrackRow.Steering.NONE, stiff.vehicle.trackSteering());
        assertEquals(0.0, stiff.turned, 0.05);
    }

    @Test
    void turningWhileDrivingFollowsTheKey() {
        for (int side : new int[] {-1, 1}) {
            Crawler c = of(Differential.TRACK, false).run(1, 0, 3).run(1, side, 3);
            assertTrue(side * c.turned > 0.6, "virou " + c.turned);
            assertTrue(c.speed() > 2.0, "" + c.speed());
        }
    }

    /** Um vao de dois blocos: um carro de quatro rodas cai nele; a esteira passa por cima. */
    @Test
    void itBridgesTrenches() {
        TerrainView trench = ground(Terrain.DIRT, p -> p.y() < 0 && !(p.z() <= -8 && p.z() > -10));
        Crawler c = new Crawler(Tire.STEEL_TRACK, 6, 20_000, Differential.TRACK, false, true, trench);
        double level = c.body.position().y();
        double lowest = level;
        for (int i = 0; i < 160; i++) {
            c.run(1, 0, DT);
            lowest = Math.min(lowest, c.body.position().y());
        }
        assertTrue(c.body.position().z() < -14, "parou em " + c.body.position().z());
        assertTrue(lowest > level - 0.35, "afundou " + (level - lowest));
    }

    /** Na lama, puxa mais que qualquer pneu; na estrada, a de borracha agarra mais que a de aco. */
    @Test
    void everyBeltHasItsGround() {
        double tires = Tire.TIRES.stream().mapToDouble(t -> t.grip(Terrain.MUD)).max().orElseThrow();
        assertTrue(Tire.WIDE_TRACK.grip(Terrain.MUD) > tires);
        assertTrue(Tire.REINFORCED_RUBBER_TRACK.grip(Terrain.ROAD) > Tire.STEEL_TRACK.grip(Terrain.ROAD));
        for (Tire a : Tire.TRACKS) {
            for (Tire b : Tire.TRACKS) {
                if (a != b) { // nenhuma e melhor em tudo
                    boolean better = b.capacityKg() > a.capacityKg() || b.topSpeed() > a.topSpeed() || b.massKg() < a.massKg();
                    for (Terrain t : Terrain.values()) {
                        better |= b.grip(t) > a.grip(t);
                    }
                    assertTrue(better, a + " ganha de " + b + " em tudo");
                }
            }
        }
    }

    /** Frouxa, ela pula os dentes: puxa bem menos, e gasta mais. */
    @Test
    void theTensionerMatters() {
        Crawler tight = new Crawler(Tire.STEEL_TRACK, 5, 40_000, Differential.TRACK, false, true, flat(Terrain.DIRT)).run(1, 0, 1.5);
        Crawler loose = new Crawler(Tire.STEEL_TRACK, 5, 40_000, Differential.TRACK, false, false, flat(Terrain.DIRT)).run(1, 0, 1.5);
        assertTrue(tight.speed() > 1.1 * loose.speed(), tight.speed() + " e " + loose.speed());
        assertTrue(loose.vehicle.wear(1) > 1.2 * tight.vehicle.wear(1), loose.vehicle.wear(1) + " em " + loose.moved() + " m, e " + tight.vehicle.wear(1) + " em " + tight.moved());
        assertTrue(TrackRow.carried(4, 0) && !TrackRow.carried(6, 0) && TrackRow.carried(6, 1) && !TrackRow.carried(12, 1));
    }

    @Test
    void parkedItStays() {
        Crawler c = of(Differential.TRACK, false);
        double before = c.moved();
        c.run(0, 0, 4);
        assertTrue(Math.abs(c.moved() - before) < 0.05, "andou " + c.moved() + " " + c.body.position() + c.vehicle.instruments());
        assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_TRACK));
        Crawler heavy = new Crawler(Tire.LIGHT_RUBBER_TRACK, 5, 60_000, Differential.TRACK, false, true, flat(Terrain.DIRT));
        assertTrue(heavy.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_TRACK));
    }
}
