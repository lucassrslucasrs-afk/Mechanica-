package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import com.mechanica.structures.vehicle.VehicleBuilder.Advice;
import com.mechanica.structures.vehicle.VehicleBuilderTest.Craft;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Veiculos movidos a oleo. A frente e o norte (-Z). */
class HydraulicsTest {
    private static final GridPos SEAT = new GridPos(0, 2, 1);

    /** Carro pesado de seis rodas, motor atras com uma ponta para a frente, e as barras no meio. */
    private static Craft truck() {
        Craft c = new Craft();
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1);
        for (int z = 0; z < 7; z++) {
            c.rod(0, 1, z);
            c.plain(300, -1, 1, z).plain(300, 1, 1, z);
        }
        c.engineAlong(0, 0, 6);
        for (int x : new int[] {-2, 2}) {
            c.frame(x, 1, 0).frame(x, 1, 3).frame(x, 1, 6).wheel(x, 0, 0).wheel(x, 0, 3).wheel(x, 0, 6);
        }
        return c;
    }

    /** O que esta na altura das rodas fica fino, como as pecas do jogo, para nao se arrastar. */
    private static Craft rolling(Craft c) {
        return c.wheels(WheelSpec.DEFAULT).ready(SEAT, 0);
    }

    /** Bomba na ponta do motor, reservatorio do lado e o distribuidor embaixo das barras. */
    private static Craft pumped(double liters, double dirt) {
        Craft c = truck().oil(HydraulicPart.PUMP, Face.SOUTH, 0, 0, 5).oil(new HydraulicSpec(HydraulicPart.RESERVOIR, 1, liters, dirt), -1, 0, 5);
        c.oil(HydraulicPart.HOSE, 0, 0, 4).oil(HydraulicPart.DISTRIBUTOR, 0, 0, 3);
        return c;
    }

    /** Braco na frente. A mangueira vai so ate a junta. @param tip kg na ponta */
    private static Craft digger(Craft c, double tip) {
        for (int z = -1; z < 3; z++) {
            c.oil(HydraulicPart.HOSE, 0, 0, z);
        }
        c.bend(JointKind.ARM, false, Face.NORTH, 0, 1, -1);
        c.nodes.remove(new GridPos(0, 1, -1));
        return c.frame(0, 1, -2).frame(0, 1, -3).plain(tip, 0, 1, -4).ready(SEAT, 0);
    }

    @Test
    void anArmRunsOnOilAloneAndLiftsMoreThanAShaft() {
        Craft c = digger(pumped(100, 0), 5000);
        assertEquals(Advice.NONE, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        c.run(0, 0, 0, 1);
        assertEquals(250.0, c.vehicle.instruments().oil().bar(), 1.0);
        assertEquals(100.0, c.vehicle.instruments().oil().liters());
        c.armKeys = PilotKeys.arms(1, 0, 0, 0);
        c.run(0, 0, 0, 1);
        assertTrue(c.limbs.angle(0) > 0.3, "" + c.limbs.angle(0));
        assertTrue(c.vehicle.instruments().powerKilowatts() > 50.0, "" + c.vehicle.instruments().powerKilowatts());
        c.vehicle.setRunning(false);
        c.run(0, 0, 0, 1);
        double held = c.limbs.angle(0);
        c.run(0, 0, 0, 2);
        assertEquals(held, c.limbs.angle(0), 0.01, "sem motor ele fica onde esta");
        assertEquals(0.0, c.vehicle.instruments().oil().bar());
    }

    @Test
    void dirtTakesTheStrengthAndLittleOilTheSpeed() {
        Craft c = digger(pumped(100, 1.0), 8000);
        c.armKeys = PilotKeys.arms(1, 0, 0, 0);
        c.run(0, 0, 0, 1);
        assertEquals(0.0, c.limbs.angle(0));
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_ARM));
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.DIRTY_OIL));

        Craft full = digger(pumped(100, 0), 500);
        Craft half = digger(pumped(10, 0), 500);
        assertEquals(Advice.LOW_OIL, VehicleBuilder.joints(half.built, half.limbs, half.arms));
        for (Craft d : new Craft[] {full, half}) {
            d.armKeys = PilotKeys.arms(1, 0, 0, 0);
            d.run(0, 0, 0, 1);
        }
        assertEquals(0.5, half.limbs.angle(0) / full.limbs.angle(0), 0.12);
        assertTrue(half.vehicle.instruments().warnings().contains(VehicleState.Warning.LOW_OIL));
        Craft dry = digger(pumped(0, 0), 500);
        dry.armKeys = PilotKeys.arms(1, 0, 0, 0);
        dry.run(0, 0, 0, 1);
        assertEquals(0.0, dry.limbs.angle(0));
    }

    @Test
    void theAdviceTellsWhatIsMissing() {
        Craft idle = truck().oil(HydraulicPart.RESERVOIR, 1, 0, 3).oil(HydraulicPart.PUMP, Face.UP, 0, 0, 3);
        assertEquals(Advice.NO_PUMP, VehicleBuilder.joints(digger(idle, 100).built, null, null));
        Craft lone = truck().bend(JointKind.CYLINDER, false, Face.NORTH, 0, 1, -1).frame(0, 1, -2).ready(SEAT, 0);
        assertEquals(Advice.NO_HOSE, VehicleBuilder.joints(lone.built, lone.limbs, lone.arms));
        Craft loose = pumped(100, 0);
        loose.remove(0, 0, 3).blocks.remove(new GridPos(0, 0, 3));
        loose.oil(HydraulicPart.HOSE, 0, -1, 3).oil(HydraulicPart.HOSE, 0, -1, 4).oil(HydraulicPart.HOSE, 0, -1, 2);
        loose = digger(loose, 100);
        assertEquals(Advice.NONE, VehicleBuilder.joints(loose.built, loose.limbs, loose.arms), "a barra encosta na junta");
    }

    /** O distribuidor comanda uma junta em que nenhuma barra encosta. */
    @Test
    void theDistributorTakesTheCommandAlongTheHoses() {
        for (boolean with : new boolean[] {true, false}) {
            Craft c = pumped(100, 0);
            if (!with) {
                c.oil(HydraulicPart.HOSE, 0, 0, 3);
            }
            c.remove(0, 1, 0).blocks.remove(new GridPos(0, 1, 0));
            c.frame(0, 1, 0).put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 2);
            c = digger(c, 100);
            assertEquals(with ? Advice.NONE : Advice.NO_JOINT_CONTROL, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        }
    }

    @Test
    void aCylinderPushesUpAndComesBack() {
        for (double valve : new double[] {1.0, 0.25}) {
            Craft c = pumped(100, 0);
            c.oil(HydraulicPart.HOSE, 1, 0, 3).oil(new HydraulicSpec(HydraulicPart.VALVE, valve, 0, 0), 2, 0, 3).oil(HydraulicPart.HOSE, 3, 0, 3).oil(HydraulicPart.HOSE, 3, 1, 3).oil(HydraulicPart.HOSE, 3, 2, 3)
                    .oil(HydraulicPart.HOSE, 2, 2, 3).frame(1, 2, 4).frame(1, 1, 4);
            c.bend(JointKind.CYLINDER, false, Face.UP, 1, 2, 3).plain(6000, 1, 3, 3).ready(SEAT, 0);
            assertEquals(Advice.NONE, VehicleBuilder.joints(c.built, c.limbs, c.arms));
            c.run(0, 0, 0, 1);
            c.armKeys = PilotKeys.arms(1, 0, 0, 0);
            c.run(0, 0, 0, 1);
            double up = c.limbs.angle(0);
            assertEquals(0.5 * valve, up, 0.1 * valve + 0.03);
            c.run(0, 0, 0, 20);
            assertEquals(2.0, c.limbs.angle(0), 1.0e-6);
            Vector3d top = c.limbs.place(1, new Vector3d(1.5, 3.5, 3.5), new Vector3d());
            assertEquals(5.5, top.y, 1.0e-6);
            c.armKeys = PilotKeys.arms(-1, 0, 0, 0);
            c.run(0, 0, 0, 20);
            assertEquals(0.0, c.limbs.angle(0), 1.0e-6);
            assertTrue(c.body.velocity().length() < 0.1);
        }
    }

    /** Duas juntas de uma vez pedem mais do que uma bomba empurra. */
    @Test
    void twoArmsShareOnePump() {
        double[] angle = new double[2];
        for (int both = 0; both < 2; both++) {
            Craft c = pumped(100, 0);
            for (int z = -1; z < 3; z++) {
                c.oil(HydraulicPart.HOSE, 0, 0, z);
            }
            c.bend(JointKind.ARM, false, Face.NORTH, 0, 1, -1).frame(0, 1, -2).bend(JointKind.ARM, false, Face.NORTH, 0, 1, -3).frame(0, 1, -4).ready(SEAT, 0);
            c.armKeys = PilotKeys.arms(1, 0, both, 0);
            c.run(0, 0, 0, 1.5);
            angle[both] = c.limbs.angle(0);
        }
        assertEquals(8.0 / 11.5, angle[1] / angle[0], 0.08);
    }

    /** Motores hidraulicos direto nas rodas, sem eixo nenhum entre elas e o motor. */
    @Test
    void oilTurnsTheWheels() {
        for (boolean full : new boolean[] {true, false}) {
            Craft c = pumped(full ? 100 : 0, 0);
            for (int x : new int[] {-1, 1}) {
                c.oil(HydraulicPart.MOTOR, x < 0 ? Face.WEST : Face.EAST, x, 0, 3);
            }
            rolling(c);
            assertEquals(full ? Advice.NONE : Advice.LOW_OIL, VehicleBuilder.joints(c.built, null, null));
            Vector3d from = new Vector3d(c.body.position());
            c.run(0, 0, 0, 1);
            c.run(1, 0, 0, 6);
            double gone = from.z - c.body.position().z();
            assertTrue(full ? gone > 10.0 : Math.abs(gone) < 0.5, "andou " + gone);
            assertFalse(full && c.vehicle.instruments().warnings().contains(VehicleState.Warning.JAMMED));
        }
    }

    /** Esteiras giradas por motores a oleo de uma bomba so: as valvulas deixam cada lado girar diferente, e a maquina vira no lugar. */
    @Test
    void oilDrivenTracksTurnOnTheSpot() {
        for (int side : new int[] {-1, 1}) {
            Craft c = pumped(100, 0);
            for (int x : new int[] {-2, 2}) {
                for (int z = 0; z < 7; z++) {
                    TrackRole role = z == 3 ? TrackRole.SPROCKET : z == 0 ? TrackRole.TENSIONER : z == 6 ? TrackRole.IDLER : z == 1 ? TrackRole.CARRIER : TrackRole.ROLLER;
                    c.put(VehicleBlock.wheel(new WheelSpec(role, Tire.STEEL_TRACK)), role.massKg() + 160, x, 0, z);
                }
                c.oil(HydraulicPart.MOTOR, x < 0 ? Face.WEST : Face.EAST, x / 2, 0, 3);
            }
            c.ready(SEAT, 0);
            assertEquals(TrackRow.Steering.CROSS, c.vehicle.trackSteering());
            c.run(0, 0, 0, 1);
            Vector3d from = new Vector3d(c.body.position());
            Vector3d nose = c.body.orientation().transform(new Vector3d(0, 0, -1));
            c.run(0, side, 0, 3);
            Vector3d now = c.body.orientation().transform(new Vector3d(0, 0, -1));
            double turned = Math.atan2(nose.x * now.z - nose.z * now.x, nose.x * now.x + nose.z * now.z); // positivo = direita
            assertTrue(side * turned > 0.5, "virou " + turned);
            assertTrue(from.distance(c.body.position()) < 1.0, "andou " + from.distance(c.body.position()));
        }
    }

    @Test
    void theSteeringUnitHelpsOnlyWithPressure() {
        double[] angle = new double[3];
        for (int i = 0; i < 3; i++) {
            Craft c = pumped(i == 1 ? 100 : 0, 0);
            if (i > 0) {
                c.oil(HydraulicPart.STEERING, 0, 1, 2).oil(HydraulicPart.HOSE, 0, 0, 2);
            }
            rolling(c.rod(-1, 1, 0).rod(1, 1, 0).rod(-1, 0, 0).rod(1, 0, 0));
            assertTrue(c.vehicle.parts().wheels().stream().anyMatch(w -> w.steer() != 0.0));
            c.run(0, 0, 0, 1);
            c.run(0, 1, 0, 1);
            angle[i] = c.vehicle.steering();
        }
        assertEquals(Vehicle.OIL_STEER, angle[1] / angle[0], 0.02);
        assertTrue(angle[2] < 0.7 * angle[0]);
    }

    @Test
    void theBucketNeedsOilForStone() {
        assertTrue(Digging.seconds(0.5, 0.0) < 1.0);
        assertTrue(Double.isInfinite(Digging.seconds(1.5, 0.0)));
        assertTrue(Digging.seconds(1.5, 1.0) < 1.0);
        assertTrue(Digging.seconds(1.5, 0.4) > Digging.seconds(1.5, 1.0));
        assertTrue(Double.isInfinite(Digging.seconds(50.0, 1.0)) && Double.isInfinite(Digging.seconds(-1.0, 1.0)));
    }

    /** O que se enche na ponta pesa, e muda so o peso. */
    @Test
    void cargoWeighsOnTheArm() {
        Craft c = digger(pumped(100, 0), 2000);
        c.run(0, 0, 0, 1);
        double before = c.arms.load();
        double kg = c.body.massKg();
        c.arms.setCargo(1, 9000, new Vector3d(0.5, 1.5, -3.5));
        assertEquals(kg + 9000, c.body.massKg(), 1.0e-6);
        assertTrue(c.arms.load() > before + 0.5);
        c.armKeys = PilotKeys.arms(1, 0, 0, 0);
        c.run(0, 0, 0, 1);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_ARM));
        c.arms.setCargo(1, 0, new Vector3d());
        c.run(0, 0, 0, 1);
        assertTrue(c.limbs.angle(0) > 0.3);
        assertEquals(kg, c.body.massKg(), 1.0e-6);
    }

    @Test
    void theOilGetsDirtyMuchSlowerWithAFilter() {
        double[] dirt = new double[2];
        for (int i = 0; i < 2; i++) {
            Craft c = pumped(100, 0);
            if (i == 1) {
                c.oil(HydraulicPart.FILTER, 1, 0, 4);
            }
            c = digger(c, 100);
            for (int n = 0; n < 6; n++) {
                c.armKeys = PilotKeys.arms(n % 2 == 0 ? 1 : -1, 0, 0, 0);
                c.run(0, 0, 0, 1);
            }
            dirt[i] = c.vehicle.instruments().oil().dirt();
        }
        assertTrue(dirt[0] > 2.0e-4 && dirt[0] < 2.0e-3, "" + dirt[0]);
        assertEquals(0.04, dirt[1] / dirt[0], 0.01);
    }

    @Test
    void theStrutsRiseWithThePumpAndHoldWithoutIt() {
        Craft c = pumped(100, 0);
        c.wheels(new WheelSpec(Tire.PLAIN_LARGE, new Rig(SuspensionKind.HYDRAULIC, null, Damper.INDUSTRIAL, 1)));
        c.ready(SEAT, 0);
        assertEquals(Advice.NO_HOSE, VehicleBuilder.joints(c.built, null, null));
        c.run(0, 0, 0, 2);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.NO_PRESSURE));
        for (int x = -1; x < 2; x++) {
            for (int z = 0; z < 7; z++) {
                if (x != 0 || z < 5) {
                    c.oil(HydraulicPart.HOSE, x, 0, z);
                }
            }
        }
        c.oil(HydraulicPart.RESERVOIR, -1, 0, 5).oil(HydraulicPart.RESERVOIR, 1, 0, 5);
        c.wheels(c.blocks.get(new GridPos(2, 0, 3)).wheel()).ready(SEAT, 0);
        assertEquals(Advice.NONE, VehicleBuilder.joints(c.built, null, null));
        c.run(0, 0, 0, 6);
        assertEquals(1.0, c.vehicle.strutPressure());
        double normal = c.body.position().y();
        assertTrue(c.vehicle.nextRide());
        c.run(0, 0, 0, 5);
        assertEquals(0.2, c.body.position().y() - normal, 0.04);
        c.vehicle.nextRide();
        c.vehicle.setRunning(false);
        c.run(0, 0, 0, 5);
        assertEquals(-0.2, c.body.position().y() - normal, 0.04);
        c.vehicle.nextRide();
        c.run(0, 0, 0, 5);
        assertEquals(-0.2, c.body.position().y() - normal, 0.04, "sem a bomba ele nao sobe");
        assertEquals(1.0, c.vehicle.strutPressure());
    }
}
