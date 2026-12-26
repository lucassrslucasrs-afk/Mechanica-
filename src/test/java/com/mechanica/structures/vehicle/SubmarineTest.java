package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import org.junit.jupiter.api.Test;

/** Submarinos na mesma lagoa dos barcos: superficie em -0,1 e fundo em -20. */
class SubmarineTest {
    /**
     * Casco fechado de 5 x 5 x 14 com motor eletrico, helice de 3 blocos e tres lemes.
     *
     * @param tanks fileiras de tres tanques no fundo, a partir da proa
     * @param extra kg parados no meio
     */
    private static VehicleBuilderTest.Craft submarine(int tanks, double extra, int extraAt) {
        BoatTest.Boat b = new BoatTest.Boat();
        VehicleBuilderTest.Craft c = b.craft;
        for (int z = 0; z < 14; z++) {
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y < 5; y++) {
                    if (Math.abs(x) == 2 || y == 0 || y == 4 || z == 0 || z == 13) {
                        b.hull(x, y, z, z == 0 && (Math.abs(x) == 2 || y == 0 || y == 4));
                    }
                }
            }
        }
        for (int z = 1; z <= tanks; z++) {
            for (int x = -1; x <= 1; x++) {
                c.put(VehicleBlock.of(Kind.BALLAST), 60, x, 0, z);
            }
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 1, 2).plain(15, 0, 1, 3).plain(extra, 0, 1, extraAt);
        c.ends(Face.NORTH, Face.SOUTH, 0, 1, 10).put(VehicleBlock.engine(EngineSize.LARGE_ELECTRIC_MAGNET), 360, 0, 1, 10);
        for (int z = 11; z <= 12; z++) {
            c.ends(Face.NORTH, Face.SOUTH, 0, 1, z).plain(20, 0, 1, z);
        }
        c.ends(Face.NORTH, Face.SOUTH, 0, 1, 13);
        c.propeller(Face.SOUTH, PropellerSize.LARGE_SCREW, 0, 1, 14);
        c.rod(-1, 1, 2).rod(-1, 2, 2);
        for (int z = 2; z <= 15; z++) {
            c.rod(-1, 3, z);
        }
        c.rod(0, 3, 15);
        for (int y = 0; y <= 2; y++) {
            c.put(new VehicleBlock(Kind.RUDDER, null, true, null), 15, 0, y, 15);
        }
        return b.launch(new GridPos(0, 1, 3)).craft;
    }

    private static double depth(VehicleBuilderTest.Craft c) {
        return -0.1 - c.body.position().y();
    }

    /** Boia como barco; desce com a tecla, para onde ela foi solta, sobe e volta a boiar. */
    @Test
    void itDivesHoldsItsDepthAndSurfaces() {
        VehicleBuilderTest.Craft c = submarine(12, 100, 7);
        assertEquals(VehicleKind.SUBMARINE, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        assertTrue(c.hull.enclosed());
        c.run(0, 0, 0, 20);
        assertTrue(!c.hull.submerged() && c.vehicle.instruments().ballast() == 0.0, "" + c.vehicle.instruments());
        c.run(0, 0, -1, 10);
        assertTrue(c.hull.submerged(), "" + depth(c));
        double released = depth(c);
        c.run(0, 0, 0, 20);
        double held = depth(c);
        c.run(0, 0, 0, 60);
        assertTrue(held - released < 2.5 && Math.abs(depth(c) - held) < 0.1, released + " m, " + held + " m, " + depth(c) + " m");
        assertTrue(Math.abs(c.vehicle.instruments().pitchDegrees()) < 3 && Math.abs(c.vehicle.instruments().rollDegrees()) < 1, "" + c.vehicle.instruments());
        assertEquals(0.0, c.hull.flooded(), 0.0);
        c.run(0, 0, 1, 25);
        c.run(0, 0, 0, 15);
        assertTrue(!c.hull.submerged() && c.vehicle.instruments().ballast() == 0.0 && Math.abs(c.body.velocity().y()) < 0.05, depth(c) + " m, " + c.vehicle.instruments());
    }

    /** No fundo ele anda, vira e mantem a profundidade, mesmo com o peso fora do meio. */
    @Test
    void itSailsUnderwater() {
        VehicleBuilderTest.Craft c = submarine(12, 1500, 4);
        c.run(0, 0, -1, 12);
        c.run(0, 0, 0, 10);
        double deep = depth(c);
        c.run(1, 0, 0, 25);
        double fast = c.speed();
        double pitch = c.vehicle.instruments().pitchDegrees();
        double h = c.vehicle.instruments().headingDegrees();
        c.run(1, 1, 0, 8);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        String seen = fast + " m/s, " + pitch + " graus, virou " + turned + ", de " + deep + " a " + depth(c) + " m, " + c.vehicle.instruments();
        assertTrue(fast > 4 && Math.abs(pitch) < 12 && turned > 25 && Math.abs(c.vehicle.instruments().rollDegrees()) < 15 && Math.abs(depth(c) - deep) < 1.0 && c.hull.submerged(), seen);
    }

    /** Sem energia o ar comprimido esvazia os tanques: ele nunca fica preso no fundo. */
    @Test
    void withoutPowerItComesUp() {
        VehicleBuilderTest.Craft c = submarine(12, 100, 7);
        c.run(0, 0, -1, 15);
        assertTrue(depth(c) > 4, "" + depth(c));
        c.run(0, 0, -1, 40, 0.0);
        assertTrue(!c.hull.submerged() && c.vehicle.instruments().ballast() == 0.0, depth(c) + " m");
    }

    /** Poucos tanques: enche tudo, avisa e continua boiando. */
    @Test
    void tooFewTanksWarn() {
        VehicleBuilderTest.Craft c = submarine(4, 100, 7);
        c.run(0, 0, -1, 30);
        assertTrue(!c.hull.submerged() && c.vehicle.instruments().warnings().contains(VehicleState.Warning.TOO_LIGHT), "" + c.vehicle.instruments());
    }
}
