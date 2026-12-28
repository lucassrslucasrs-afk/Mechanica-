package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import com.mechanica.structures.vehicle.VehicleBuilderTest.Craft;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Veiculos que se dobram. A frente e o norte (-Z). */
class JointTest {
    private static final GridPos SEAT = new GridPos(0, 2, 1);

    /** Duas metades com duas rodas cada; motor atras, eixo atravessando a articulacao. @param pilotBehind o piloto vai na metade de tras */
    private static Craft bending(boolean rods) {
        Craft c = new Craft();
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1);
        for (int z = 0; z < 3; z++) {
            c.frame(0, 1, z);
            c.frame(0, 1, z + 4);
        }
        c.bend(JointKind.CHASSIS, false, Face.SOUTH, 0, 1, 3);
        if (rods) {
            c.rod(0, 1, 0).rod(0, 1, 1).rod(0, 1, 2);
        }
        c.engine(0, 0, 5);
        for (int x : new int[] {-1, 1}) {
            for (int z : new int[] {1, 5}) {
                c.wheel(x, 0, z).frame(x, 1, z);
            }
        }
        return c.frame(0, 0, 1).ready(SEAT, 0);
    }

    @Test
    void theJointSplitsTheVehicle() {
        Craft c = bending(true);
        assertEquals(2, c.limbs.size());
        assertTrue(c.limbs.stuck().isEmpty());
        assertEquals(0, c.limbs.limbOf(SEAT), "com rodas dos dois lados manda a parte do piloto");
        assertEquals(1, c.limbs.limbOf(new GridPos(0, 0, 5)));
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        assertEquals(VehicleBuilder.Advice.NO_JOINT_CONTROL, VehicleBuilder.joints(bending(false).built, c.limbs, null));
        c = new Craft().frame(0, 0, 0).frame(1, 0, 0).frame(1, 0, 1).frame(1, 0, 2).frame(0, 0, 2).bend(JointKind.CHASSIS, false, Face.SOUTH, 0, 0, 1);
        Limbs ring = Limbs.find(c.cells.keySet(), c.blocks, null, null);
        assertEquals(1, ring.size());
        assertEquals(1, ring.stuck().size());
        assertNull(Limbs.find(c.cells.keySet(), new java.util.TreeMap<>(), null, null));
    }

    /** O volante dobra, ele faz a curva para o lado certo e, solto, volta a ficar reto. */
    @Test
    void theSteeringBendsItInTheMiddle() {
        for (int side : new int[] {1, -1}) {
            Craft c = bending(true);
            c.run(0, 0, 0, 1);
            c.run(1, 0, 0, 2);
            double heading = c.vehicle.instruments().headingDegrees();
            c.run(1, side, 0, 3);
            double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - heading, 360.0);
            assertTrue(turned * side > 20.0, "virou " + turned);
            assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 15.0);
            c.run(0, 0, 0, 2);
            assertEquals(0.0, c.limbs.angle(0), 0.02);
        }
    }

    /** Parado, dobrar nao faz o veiculo sair do lugar nem ganhar velocidade. */
    @Test
    void bendingStandingStillStaysPut() {
        Craft c = bending(true);
        c.run(0, 0, 0, 1);
        Vector3d from = new Vector3d(c.body.position());
        c.run(0, 1, 0, 4);
        assertTrue(Math.abs(c.limbs.angle(0)) > 0.3);
        assertTrue(from.distance(c.body.position()) < 0.4, "" + from.distance(c.body.position()));
        assertTrue(c.body.velocity().length() < 0.05);
    }

    /** Carro com base giratoria e braco de duas juntas. @param tip peso na ponta (kg) */
    private static Craft crane(double tip, boolean power) {
        Craft c = new Craft();
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1);
        for (int z = 0; z < 7; z++) {
            c.rod(0, 1, z);
            c.plain(200, -1, 1, z).plain(200, 1, 1, z);
        }
        c.engine(0, 0, 5);
        for (int x : new int[] {-2, 2}) {
            c.wheel(x, 1, 0).wheel(x, 1, 3).wheel(x, 1, 6);
        }
        c.bend(JointKind.TURNTABLE, false, Face.UP, 0, 2, 5);
        if (power) {
            c.nodes.put(new GridPos(0, 1, 5), c.nodes.get(new GridPos(0, 2, 5)));
            c.nodes.put(new GridPos(0, 0, 5), com.mechanica.mechanical.grid.DriveTrace.Node.of(java.util.Map.of(Face.UP, com.mechanica.mechanical.grid.Transmission.DIRECT)));
        }
        c.frame(0, 3, 5).frame(0, 4, 5).bend(JointKind.ARM, false, Face.NORTH, 0, 4, 4);
        c.frame(0, 4, 3).frame(0, 4, 2).bend(JointKind.ARM, false, Face.NORTH, 0, 4, 1).frame(0, 4, 0).plain(tip, 0, 4, -1);
        return c.ready(SEAT, 0);
    }

    private static Vector3d tip(Craft c) {
        int limb = c.limbs.size() - 1;
        return c.body.toWorld(c.limbs.place(limb, new Vector3d(0.5, 4.5, -0.5), new Vector3d()), new Vector3d());
    }

    @Test
    void anArmLiftsAndTurnsWithItsKeys() {
        Craft c = crane(100, true);
        assertEquals(4, c.limbs.size());
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        c.run(0, 0, 0, 1);
        double before = tip(c).y;
        c.armKeys = PilotKeys.arms(1, 0, 0, 0);
        c.run(0, 0, 0, 1);
        assertTrue(tip(c).y - before > 1.0, "" + (tip(c).y - before));
        assertTrue(c.vehicle.instruments().powerKilowatts() > 0.3);
        c.armKeys = 0;
        c.run(0, 0, 0, 1);
        double held = tip(c).y;
        c.run(0, 0, 0, 3);
        assertEquals(held, tip(c).y, 0.05, "solto, ele fica onde esta");
        c.armKeys = PilotKeys.arms(0, 1, 0, 0);
        c.run(0, 0, 0, 2);
        assertTrue(tip(c).x > 2.0, "para a direita: " + tip(c).x);
        c.armKeys = PilotKeys.arms(-1, 0, -1, 0);
        c.run(0, 0, 0, 5);
        assertTrue(tip(c).y > -0.5, "atravessou o chao: " + tip(c).y);
    }

    @Test
    void anArmNeedsTheEngineAndCannotLiftTooMuch() {
        Craft c = crane(100, false);
        assertEquals(VehicleBuilder.Advice.NO_JOINT_POWER, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        c.armKeys = PilotKeys.arms(1, 1, 1, 0);
        c.run(0, 0, 0, 2);
        assertEquals(0.0, c.limbs.angle(1));
        c = crane(3000, true);
        assertEquals(VehicleBuilder.Advice.HEAVY_ARM, VehicleBuilder.joints(c.built, c.limbs, c.arms));
        c.armKeys = PilotKeys.arms(1, 0, 0, 0);
        c.run(0, 0, 0, 0.5);
        assertEquals(0.0, c.limbs.angle(1));
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.WEAK_ARM));
        assertNotNull(c.arms);
    }

    /** Voltar tudo ao lugar devolve o corpo com a massa de antes, sem sair do lugar. */
    @Test
    void straightenedItIsTheSameBody() {
        Craft c = crane(100, true);
        c.armKeys = PilotKeys.arms(1, 1, 0, 0);
        c.run(0, 0, 0, 2);
        Vector3d wheel = c.body.toWorld(new Vector3d(-2, 1, 0), new Vector3d());
        double[] was = c.arms.straighten();
        assertEquals(0.0, c.body.mass().center().distance(new Vector3d(c.mass.center())), 1.0e-9);
        assertEquals(0.0, c.body.toWorld(new Vector3d(-2, 1, 0), new Vector3d()).distance(wheel), 1.0e-9);
        c.arms.restore(was);
        assertTrue(c.limbs.angle(1) > 0.5);
    }
}
