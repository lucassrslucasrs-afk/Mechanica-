package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Naves inteiras, so com as teclas ou o piloto automatico. A frente e o norte. */
class CraftTest {
    private static final GridPos SEAT = new GridPos(0, 1, 3);

    /** A nave do manual: 5 x 6 x 9, quatro propulsores para cima e dois para a frente. O chao dela fica em y = 0. */
    static VehicleBuilderTest.Craft shuttle(int gyros, double cargo) {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        for (int z = 0; z <= 8; z++) {
            for (int x = -1; x <= 1; x++) {
                c.plain(10, x, 0, z);
                if (z == 0) {
                    c.slope(x, 1, z);
                } else if (z == 1) {
                    c.slope(x, 2, z);
                } else if (z == 2 || z == 8) {
                    c.slope(x, 3, z);
                } else {
                    c.plain(10, x, 3, z);
                }
                if (z > 0 && (x != 0 || z == 8)) {
                    c.plain(10, x, 1, z);
                }
                if (z > 1 && (x != 0 || z == 8)) {
                    c.plain(10, x, 2, z);
                }
            }
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 1, 2).plain(15, 0, 1, 3).plain(15, 0, 1, 4).plain(800, 0, 1, 5).plain(300, 0, 1, 6).plain(40, 0, 1, 1).plain(cargo, 0, 1, 7);
        for (int i = 0; i < gyros; i++) {
            c.put(VehicleBlock.of(Kind.GYRO), 250, 0, 2, 5 + i);
        }
        for (int side : new int[] {-1, 1}) {
            c.slope(2 * side, 0, 1).slope(2 * side, 0, 8).slope(2 * side, 1, 6);
            for (int z = 3; z <= 6; z++) {
                c.plain(10, 2 * side, 0, z);
            }
            c.put(VehicleBlock.thruster(EngineSize.THRUSTER, Face.UP), 180, 2 * side, 0, 2).put(VehicleBlock.thruster(EngineSize.THRUSTER, Face.UP), 180, 2 * side, 0, 7);
            c.put(VehicleBlock.thruster(EngineSize.THRUSTER, Face.NORTH), 180, 2 * side, 1, 7);
            c.gear(side, -1, 1).gear(side, -1, 8);
        }
        return c.ready(SEAT, 0);
    }

    /** Nave cargueira de 13 x 7 x 41: oito propulsores grandes para cima e quatro para a frente. */
    static VehicleBuilderTest.Craft hauler(double cargo) {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        for (int z = 0; z < 40; z++) {
            for (int x = -4; x <= 4; x++) {
                for (int y = 1; y <= 6; y++) {
                    if (Math.abs(x) == 4 || y == 1 || y == 6 || z == 0 || z == 39) {
                        c.plain(10, x, y, z);
                    }
                }
            }
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 2).plain(15, 0, 2, 3);
        for (int i = 0; i < 6; i++) {
            c.put(VehicleBlock.of(Kind.GYRO), 250, 0, 3, 16 + i).plain(800, 1, 2, 16 + i).plain(300, -1, 2, 16 + i).plain(cargo / 12, -2, 2, 16 + i).plain(cargo / 12, 2, 2, 16 + i);
        }
        for (int side : new int[] {-1, 1}) {
            for (int z : new int[] {4, 14, 24, 34}) {
                c.put(VehicleBlock.thruster(EngineSize.LARGE_THRUSTER, Face.UP), 1600, 6 * side, 2, z).frame(5 * side, 3, z).frame(6 * side, 3, z);
            }
            for (int y : new int[] {3, 6}) {
                c.put(VehicleBlock.thruster(EngineSize.LARGE_THRUSTER, Face.NORTH), 1600, 3 * side, y, 40);
            }
            c.frame(3 * side, 4, 40).frame(3 * side, 5, 40);
        }
        return c.ready(new GridPos(0, 2, 3), 0);
    }

    /** Sobe, para no ar sem mexer, anda, vira, para sozinha e pousa. */
    private static void fly(VehicleBuilderTest.Craft c, double fast) {
        assertEquals(VehicleKind.CRAFT, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        c.run(0, 0, 0, 3);
        assertEquals(0.0, c.vehicle.instruments().powerKilowatts(), 1e-6, "parada no chao nao gasta");
        c.run(0, 0, 1, 6);
        c.run(0, 0, 0, 14);
        Vector3d at = new Vector3d(c.body.position());
        assertTrue(at.y > 20, "" + at);
        c.run(0, 0, 0, 20);
        assertTrue(at.distance(c.body.position()) < 1 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 1, at + " -> " + c.body.position() + c.vehicle.instruments());
        c.run(1, 0, 0, 25);
        assertTrue(c.speed() > fast && Math.abs(c.body.position().y() - at.y) < 3, c.speed() + ", " + c.vehicle.instruments());
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 4);
        c.run(0, 0, 0, 30);
        assertTrue(Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360) > 30, "" + c.vehicle.instruments());
        assertTrue(c.body.velocity().length() < 0.3 && Math.abs(c.body.position().y() - at.y) < 3, "" + c.vehicle.instruments());
        land(c);
    }

    private static void land(VehicleBuilderTest.Craft c) {
        double fall = 0.0;
        for (int i = 0; i < 1200 && c.vehicle.instruments().powerKilowatts() > 0; i++) {
            fall = c.body.velocity().y() < -0.3 ? c.body.velocity().y() : fall;
            c.run(0, 0, -1, 0.05);
        }
        c.run(0, 0, 0, 2);
        assertTrue(fall > -1.6 && c.vehicle.instruments().powerKilowatts() == 0 && c.body.velocity().length() < 0.1, fall + ", " + c.vehicle.instruments());
    }

    @Test
    void theShuttleFlies() {
        fly(shuttle(1, 1), 45);
    }

    @Test
    void theHaulerFlies() {
        fly(hauler(60_000), 45);
    }

    /** Carga fora do meio: os propulsores repartem a forca e ela fica nivelada. */
    @Test
    void theLoadNeedNotBeInTheMiddle() {
        VehicleBuilderTest.Craft c = shuttle(1, 1500);
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        c.run(0, 0, 1, 5);
        c.run(0, 0, 0, 8);
        assertTrue(c.body.position().y() > 15 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 1, "" + c.vehicle.instruments());
    }

    /** Sobe acima do morro, vai ate o destino, atras dela, e pousa em cima dele. */
    @Test
    void theAutopilotGoesThereAndLands() {
        VehicleBuilderTest.Craft c = shuttle(1, 1);
        c.run(0, 0, 0, 3);
        Vector3d target = new Vector3d(300, 0, 900);
        assertTrue(c.vehicle.setCourse(target));
        double high = 0.0;
        double seconds = 0.0;
        for (; seconds < 180 && c.vehicle.course() != null; seconds += 0.5) {
            c.vehicle.setFloor(c.body.position().z() > 300 && c.body.position().z() < 500 ? 40 : 0);
            c.run(0, 0, 0, 0.5);
            high = c.body.position().z() > 420 && c.body.position().z() < 480 ? c.body.position().y() : high;
        }
        c.run(0, 0, 0, 1);
        Vector3d miss = new Vector3d(c.body.position()).sub(target);
        assertTrue(high > 50 && Math.hypot(miss.x, miss.z) < 3 && c.vehicle.instruments().powerKilowatts() == 0, high + ", " + miss + ", " + seconds + ", " + c.vehicle.instruments());
        assertTrue(seconds < 60, "demorou " + seconds);
        c.vehicle.setCourse(target);
        c.run(0, 1, 0, 0.5);
        assertEquals(null, c.vehicle.course(), "o piloto assume com qualquer tecla");
    }

    /** O jogo avisa ao montar o que falta. */
    @Test
    void adviceNamesWhatIsMissing() {
        assertEquals(VehicleBuilder.Advice.NO_GYRO, advice(shuttle(0, 1)));
        assertEquals(VehicleBuilder.Advice.WEAK_LIFT, advice(shuttle(1, 12_000)));
        VehicleBuilderTest.Craft c = hauler(60_000).plain(90_000, 0, 2, 38); // na ponta de tras
        c.ready(new GridPos(0, 2, 3), 0);
        assertEquals(VehicleBuilder.Advice.LIFT_OFF_CENTER, advice(c));
    }

    private static VehicleBuilder.Advice advice(VehicleBuilderTest.Craft c) {
        return VehicleBuilder.advice(c.vehicle, c.mass, c.drag);
    }

    /** Num carro, virado para a frente, ele empurra como um foguete. */
    @Test
    void aThrusterPushesACar() {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        for (int z = 0; z < 4; z++) {
            c.frame(0, 1, z);
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).put(VehicleBlock.thruster(EngineSize.THRUSTER, Face.NORTH), 180, 0, 2, 3).rod(0, 1, 0);
        for (int x : new int[] {-1, 1}) {
            c.wheel(x, 1, 0).wheel(x, 1, 3);
        }
        c.ready(new GridPos(0, 2, 1), 0);
        assertEquals(VehicleKind.GROUND, c.vehicle.kind());
        c.run(1, 0, 0, 6);
        assertTrue(c.speed() > 30, "" + c.speed());
        c.run(0, 0, 1, 8);
        assertTrue(Math.abs(c.speed()) < 0.5, "" + c.speed());
    }
}
