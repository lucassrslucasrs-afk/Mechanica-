package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import org.junit.jupiter.api.Test;

/** Voos inteiros, da pista a pista, so com as teclas. A frente e o norte. */
class AirplaneTest {
    /**
     * Bimotor de quatro lugares: fuselagem de 3 x 4 x 13, asa baixa de 17 blocos, motores em cima dela e trem de pouso que se recolhe.
     *
     * @param right se o motor da direita existe
     * @param main onde ficam as rodas de tras
     */
    static VehicleBuilderTest.Craft twin(boolean right, double cargo, int main) {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        for (int z = 0; z <= 12; z++) {
            for (int x = -1; x <= 1; x++) {
                for (int y = 1; y <= (z == 0 ? 2 : z == 1 ? 3 : 4); y++) { // o nariz sobe em degraus
                    if (x == 0 && y == 1) {
                        c.rod(x, y, z);
                    } else if (x != 0 || y == 4 || z == 0 || z == 1 && y == 3 || z == 12) {
                        c.plain(y == 3 && x != 0 && (z == 3 || z == 5 || z == 7) ? 30 : 10, x, y, z);
                    }
                }
            }
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 1).plain(15, 0, 2, 2).plain(15, 0, 2, 4).plain(15, 0, 2, 6).plain(15, 0, 2, 8).plain(cargo, 0, 2, 5);
        for (int side : new int[] {-1, 1}) {
            c.rod(side, 1, 8);
            for (int i = 2; i <= 9; i++) {
                for (int z = 5; z <= 7; z++) {
                    c.wing(Kind.WING, false, side * i, 1, z);
                }
                c.wing(Kind.CONTROL_SURFACE, false, side * i, 1, 8);
            }
            if (side < 0 || right) {
                c.engineAlong(5 * side, 2, 5).propeller(Face.NORTH, PropellerSize.MEDIUM, 5 * side, 2, 4);
            }
            c.gear(3 * side, 0, main);
            for (int i = 1; i <= 3; i++) {
                c.wing(Kind.WING, false, side * i, 1, 14).wing(Kind.CONTROL_SURFACE, false, side * i, 1, 15);
            }
        }
        c.rod(0, 1, 13).rod(0, 1, 14).rod(0, 1, 15);
        for (int y = 2; y <= 4; y++) {
            c.wing(Kind.WING, true, 0, y, 14).wing(Kind.CONTROL_SURFACE, true, 0, y, 15);
        }
        c.gear(0, 0, 1);
        return c.ready(new GridPos(0, 2, 2), 0);
    }

    /** Corre, sobe, recolhe o trem, da uma volta, baixa trem e flapes, corta o motor e deixa ele pousar. */
    @Test
    void theTwinFliesFromRunwayToRunway() {
        VehicleBuilderTest.Craft c = twin(true, 500, 7);
        assertEquals(VehicleKind.AIRPLANE, c.vehicle.kind());
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        c.run(0, 0, 0, 3);
        assertTrue(Math.abs(c.vehicle.instruments().pitchDegrees()) < 3 && c.vehicle.grounded(), "" + c.vehicle.instruments());
        c.vehicle.toggleGear();
        c.run(0, 0, 0, 1);
        assertEquals(0.0, c.vehicle.instruments().flight().gear(), "recolheu no chao");
        c.run(0, 0, 1, 9);
        c.run(-1, 0, 1, 8);
        c.vehicle.toggleGear();
        c.run(0, 0, 1, 12);
        double high = c.body.position().y();
        FlightReading up = c.vehicle.instruments().flight();
        assertTrue(high > 25 && up.gear() == 1.0 && c.speed() > 1.3 * up.stall(), high + " m, " + c.speed() + " m/s, " + up);
        double h = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 3);
        c.run(0, 0, 0, 12);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        assertTrue(turned > 15 && Math.abs(c.vehicle.instruments().rollDegrees()) < 8 && c.body.position().y() > high - 10, turned + ", " + c.vehicle.instruments());
        c.vehicle.nextFlaps();
        c.vehicle.nextFlaps();
        c.vehicle.toggleGear();
        land(c);
    }

    /** Solta o manche, corta o motor e confere o toque na pista. */
    private static void land(VehicleBuilderTest.Craft c) {
        boolean stalled = false;
        double touch = Double.NaN;
        for (int i = 0; i < 2400 && !(c.vehicle.grounded() && Math.abs(c.speed()) < 0.5); i++) {
            double falling = c.body.velocity().y();
            c.run(0, 0, -1, 0.05);
            touch = Double.isNaN(touch) && c.vehicle.grounded() ? falling : touch;
            stalled |= Double.isNaN(touch) && c.vehicle.instruments().warnings().contains(VehicleState.Warning.STALL);
        }
        assertTrue(touch > -2.5 && !stalled && Math.abs(c.speed()) < 0.5, "tocou a " + touch + " m/s, estol " + stalled + ", " + c.vehicle.instruments());
        assertTrue(Math.abs(c.vehicle.instruments().rollDegrees()) < 3 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 6, "" + c.vehicle.instruments());
    }

    /** Sem carvao no ar: abaixa o nariz, plana sem estolar e ainda chega ao chao de pe. */
    @Test
    void outOfFuelItGlides() {
        VehicleBuilderTest.Craft c = twin(true, 1, 7);
        c.run(0, 0, 1, 9);
        c.run(-1, 0, 1, 9);
        double high = c.body.position().y();
        double slowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 600 && !c.vehicle.grounded(); i++) {
            c.run(0, 0, -1, 0.05, 0.0);
            slowest = c.vehicle.instruments().flight().height() > 10 ? Math.min(slowest, c.speed() / c.vehicle.instruments().flight().stall()) : slowest;
        }
        assertTrue(high > 25 && c.vehicle.grounded() && slowest > 0.95 && Math.abs(c.vehicle.instruments().rollDegrees()) < 10, high + ", " + slowest + ", " + c.vehicle.instruments());
    }

    /** Rodas todas na frente do peso: ele senta na cauda, e o jogo avisa ao montar. */
    @Test
    void wheelsAheadOfTheWeightWarn() {
        VehicleBuilderTest.Craft c = twin(true, 1, 5);
        assertEquals(VehicleBuilder.Advice.TIPS_OVER, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
    }

    /** Perto do chao, descendo com o trem recolhido, ele avisa; flapes baixam a velocidade de estol. */
    @Test
    void theGearWarnsAndFlapsHelp() {
        VehicleBuilderTest.Craft c = twin(true, 1, 7);
        c.run(0, 0, 1, 9);
        c.run(-1, 0, 1, 8);
        c.vehicle.toggleGear();
        c.run(0, 0, 0, 5);
        double clean = c.vehicle.instruments().flight().stall();
        c.vehicle.nextFlaps();
        c.vehicle.nextFlaps();
        c.run(0, 0, 0, 5);
        double lowered = c.vehicle.instruments().flight().stall();
        assertTrue(lowered < 0.98 * clean, clean + " -> " + lowered);
        boolean warned = false;
        for (int i = 0; i < 600 && c.vehicle.instruments().flight().height() > 2; i++) {
            c.run(0, 0, -1, 0.05);
            warned |= c.vehicle.instruments().warnings().contains(VehicleState.Warning.GEAR_UP);
        }
        assertTrue(warned, "" + c.vehicle.instruments());
    }
}
