package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBlock.Kind;
import com.mechanica.physics.body.BodyState;
import java.util.List;
import org.joml.Quaterniond;
import org.joml.Vector3d;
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
        cabin(c);
        c.plain(cargo, 0, 2, 5);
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
        }
        tail(c, 3);
        c.gear(0, 0, 1);
        return c.ready(new GridPos(0, 2, 2), 0);
    }

    /** Fuselagem de 3 x 4 x 13 com quatro lugares; o nariz sobe em degraus. */
    private static void cabin(VehicleBuilderTest.Craft c) {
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
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 2, 1).plain(15, 0, 2, 2).plain(15, 0, 2, 4).plain(15, 0, 2, 6).plain(15, 0, 2, 8);
    }

    /** @param half blocos de cada lado da cauda */
    private static void tail(VehicleBuilderTest.Craft c, int half) {
        c.rod(0, 1, 13).rod(0, 1, 14).rod(0, 1, 15);
        for (int i = -half; i <= half; i++) {
            if (i != 0) {
                c.wing(Kind.WING, false, i, 1, 14).wing(Kind.CONTROL_SURFACE, false, i, 1, 15);
            }
        }
        for (int y = 2; y <= 4; y++) {
            c.wing(Kind.WING, true, 0, y, 14).wing(Kind.CONTROL_SURFACE, true, 0, y, 15);
        }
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
        assertTrue(high > 25 && up.gear() == 1.0 && c.speed() > 1.2 * up.stall(), high + " m, " + c.speed() + " m/s, " + up);
        double h = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 3);
        c.run(0, 0, 0, 12);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        assertTrue(turned > 15 && Math.abs(c.vehicle.instruments().rollDegrees()) < 8 && c.body.position().y() > high - 10, turned + ", " + c.vehicle.instruments());
        c.vehicle.nextFlaps();
        c.vehicle.nextFlaps();
        c.vehicle.toggleGear();
        land(c);
        c.run(0, 0, -1, 4);
        assertTrue(Math.abs(c.vehicle.instruments().pitchDegrees()) < 3, "sentou na cauda: " + c.vehicle.instruments());
    }

    /** O bimotor com cauda em V: duas superficies moveis a 45 graus de cada lado, no lugar de estabilizador e deriva. */
    private static VehicleBuilderTest.Craft vTail() {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        cabin(c);
        c.plain(500, 0, 2, 5);
        for (int side : new int[] {-1, 1}) {
            c.rod(side, 1, 8);
            for (int i = 2; i <= 9; i++) {
                for (int z = 5; z <= 7; z++) {
                    c.wing(Kind.WING, false, side * i, 1, z);
                }
                c.wing(Kind.CONTROL_SURFACE, false, side * i, 1, 8);
            }
            c.engineAlong(5 * side, 2, 5).propeller(Face.NORTH, PropellerSize.MEDIUM, 5 * side, 2, 4);
            c.gear(3 * side, 0, 7);
        }
        c.rod(0, 1, 13).rod(0, 1, 14).rod(0, 1, 15);
        double v = Math.toRadians(45);
        for (int i = 1; i <= 4; i++) {
            // a ponta sobe: a esquerda (oeste) com inclinacao positiva, a direita com negativa
            c.tilted(Kind.WING, v, -i, 1, 14).tilted(Kind.CONTROL_SURFACE, v, -i, 1, 15);
            c.tilted(Kind.WING, -v, i, 1, 14).tilted(Kind.CONTROL_SURFACE, -v, i, 1, 15);
        }
        c.gear(0, 0, 1);
        return c.ready(new GridPos(0, 2, 2), 0);
    }

    /** A cauda em V segura o nariz e alinha com o vento sozinha, e o aviao sobe e vira com ela. */
    @Test
    void theVTailPlaneFliesAndTurns() {
        VehicleBuilderTest.Craft c = vTail();
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        c.run(0, 0, 1, 9);
        c.run(-1, 0, 1, 8);
        c.run(0, 0, 1, 10);
        double high = c.body.position().y();
        assertTrue(high > 20 && c.speed() > c.vehicle.instruments().flight().stall(), high + " m, " + c.vehicle.instruments());
        double h = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 1, 3);
        c.run(0, 0, 1, 10);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        assertTrue(turned > 15 && Math.abs(c.vehicle.instruments().pitchDegrees()) < 15 && c.body.position().y() > high - 15, turned + ", " + c.vehicle.instruments());
    }

    /** A ficha da oficina mede as asas: a do bimotor e reta, sem diedro, e ele e estavel nos tres eixos. */
    @Test
    void theWorkshopSheetMeasuresTheWings() {
        VehicleBuilderTest.Craft c = twin(true, 500, 7);
        VehicleSheet.Airframe a = VehicleSheet.airframe(c.vehicle, c.mass, c.drag);
        assertEquals(19, a.spanMeters(), 1.5, a.toString());
        assertEquals(48, a.areaM2(), 1e-9);
        assertEquals(0, a.sweepDeg(), 3);
        assertEquals(0, a.dihedralDeg(), 1e-6);
        assertTrue(a.pitch() > 0 && a.yaw() > 0 && a.roll() >= 0 && a.marginMeters() > 0, a.toString());
        assertTrue(a.stallSpeed() > 10 && a.stallSpeed() < 40);
    }

    /** As asas dizem quanto o aviao pode levar: peso demais avisa ao montar; voando, o esforco cresce com o peso e com a manobra. */
    @Test
    void theWingsSetTheMaximumWeightAndFeelEveryPull() {
        VehicleBuilderTest.Craft light = twin(true, 500, 7);
        assertEquals(48 * AirframeLoad.KG_PER_M2, light.vehicle.maxTakeoffKg(), 1e-9);
        VehicleSheet.Airframe sheet = VehicleSheet.airframe(light.vehicle, light.mass, light.drag);
        assertEquals(light.vehicle.maxTakeoffKg() - light.mass.massKg(), sheet.payloadKg(), 1e-6);
        assertTrue(sheet.payloadKg() > 0, sheet.toString());
        VehicleBuilderTest.Craft heavy = twin(true, 500 + sheet.payloadKg() + 500, 7);
        assertEquals(VehicleBuilder.Advice.TOO_HEAVY_FOR_WINGS, VehicleBuilder.advice(heavy.vehicle, heavy.mass, heavy.drag));
        // em voo reto, o esforco e o peso sobre o que a asa aguenta no limite
        double[] level = new double[2];
        VehicleBuilderTest.Craft[] both = {light, twin(true, 500 + 0.5 * sheet.payloadKg(), 7)};
        for (int k = 0; k < 2; k++) {
            VehicleBuilderTest.Craft c = both[k];
            c.body.moveTo(new BodyState(new Vector3d(0, 300, 0), new Quaterniond(), new Vector3d(c.vehicle.axes().forward()).mul(45), new Vector3d()));
            c.run(0, 0, 1, 12);
            level[k] = c.vehicle.instruments().strain();
            double expected = c.mass.massKg() / (AirframeLoad.LIMIT_G * c.vehicle.maxTakeoffKg());
            assertEquals(expected, level[k], 0.35 * expected, "voo reto: " + c.vehicle.instruments());
            assertFalse(c.vehicle.instruments().warnings().contains(VehicleState.Warning.AIRFRAME_LIMIT));
        }
        assertTrue(level[1] > level[0]);
        // muito depressa (430 km/h) e de nariz para cima: a asa passa do limite e o painel avisa
        VehicleBuilderTest.Craft c = light;
        Vector3d right = new Vector3d(c.vehicle.axes().forward()).cross(c.vehicle.axes().up());
        c.body.moveTo(new BodyState(new Vector3d(0, 300, 0), new Quaterniond().fromAxisAngleRad(right.x, right.y, right.z, Math.toRadians(12)), new Vector3d(c.vehicle.axes().forward()).mul(120), new Vector3d()));
        boolean warned = false;
        for (int i = 0; i < 6; i++) {
            c.run(0, 0, 1, 0.05);
            warned |= c.vehicle.instruments().warnings().contains(VehicleState.Warning.AIRFRAME_LIMIT);
        }
        assertTrue(warned, "" + c.vehicle.instruments());
    }

    /** Alem da carga de ruptura, a faixa que mais sustenta rasga: o aviao avisa e sustenta menos dali em diante. */
    @Test
    void pullingPastTheUltimateLoadTearsAWing() {
        VehicleBuilderTest.Craft c = twin(true, 500, 7);
        Vector3d right = new Vector3d(c.vehicle.axes().forward()).cross(c.vehicle.axes().up());
        c.body.moveTo(new BodyState(new Vector3d(0, 400, 0), new Quaterniond().fromAxisAngleRad(right.x, right.y, right.z, Math.toRadians(12)), new Vector3d(c.vehicle.axes().forward()).mul(150), new Vector3d()));
        List<Integer> torn = new java.util.ArrayList<>();
        for (int i = 0; i < 10 && torn.isEmpty(); i++) {
            c.run(0, 0, 1, 0.05);
            torn.addAll(c.vehicle.takeTorn());
        }
        assertFalse(torn.isEmpty(), "" + c.vehicle.instruments());
        assertTrue(c.built.wingCells().get(torn.get(0)).size() > 0, "a faixa sabe seus blocos");
        c.run(0, 0, 1, 0.05);
        assertTrue(c.vehicle.instruments().warnings().contains(VehicleState.Warning.TORN_WING));
        assertTrue(c.vehicle.takeTorn().stream().noneMatch(torn::contains), "a mesma faixa nao rasga duas vezes");
    }

    /** Montado com blocos de asa rasgados: estola mais depressa e leva menos peso. */
    @Test
    void tornBlocksMakeAWeakerWing() {
        VehicleBuilderTest.Craft good = twin(true, 500, 7);
        VehicleBuilderTest.Craft torn = new VehicleBuilderTest.Craft();
        cabin(torn);
        torn.plain(500, 0, 2, 5);
        for (int side : new int[] {-1, 1}) {
            torn.rod(side, 1, 8);
            for (int i = 2; i <= 9; i++) {
                for (int z = 5; z <= 7; z++) {
                    torn.put(VehicleBlock.wing(Kind.WING, false, Face.NORTH, 0.0, i >= 6), 12, side * i, 1, z); // as pontas rasgadas
                }
                torn.wing(Kind.CONTROL_SURFACE, false, side * i, 1, 8);
            }
            torn.engineAlong(5 * side, 2, 5).propeller(Face.NORTH, PropellerSize.MEDIUM, 5 * side, 2, 4);
            torn.gear(3 * side, 0, 7);
        }
        tail(torn, 3);
        torn.gear(0, 0, 1);
        torn = torn.ready(new GridPos(0, 2, 2), 0);
        VehicleSheet.Airframe a = VehicleSheet.airframe(good.vehicle, good.mass, good.drag);
        VehicleSheet.Airframe b = VehicleSheet.airframe(torn.vehicle, torn.mass, torn.drag);
        assertTrue(b.stallSpeed() > a.stallSpeed() && b.maxTakeoffKg() < a.maxTakeoffKg(), a + " / " + b);
    }

    /** Toque depressa no chao gasta a suspensao e avisa; o pouso normal nao. */
    @Test
    void aHardLandingWearsTheGear() {
        double[] worn = new double[2];
        boolean[] warned = new boolean[2];
        double[] drop = {1.0, 6.0};
        for (int k = 0; k < 2; k++) {
            VehicleBuilderTest.Craft c = twin(true, 500, 7);
            c.run(0, 0, 0, 1); // assenta no chao
            double before = c.vehicle.worstWear();
            c.body.moveTo(new BodyState(new Vector3d(c.body.position()).add(0, 0.3, 0), new Quaterniond(c.body.orientation()), new Vector3d(0, -drop[k], 0), new Vector3d()));
            for (int i = 0; i < 40; i++) {
                c.run(0, 0, 0, 0.05);
                warned[k] |= c.vehicle.instruments().warnings().contains(VehicleState.Warning.HARD_LANDING);
            }
            worn[k] = c.vehicle.worstWear() - before;
        }
        assertFalse(warned[0]);
        assertTrue(warned[1] && worn[1] > 0.05 && worn[1] > 5 * worn[0], java.util.Arrays.toString(worn));
    }

    /** Peso demais na cauda: o centro de massa passa da asa, o aviao avisa, e no ar o nariz foge sem que nada o segure. */
    @Test
    void aTailHeavyPlaneWarnsAndWillNotHoldItsNose() {
        VehicleBuilderTest.Craft good = twin(true, 500, 7);
        VehicleBuilderTest.Craft bad = twin(true, 500, 12);
        bad.plain(2500, 0, 2, 12);
        bad = bad.ready(new GridPos(0, 2, 2), 0);
        assertEquals(VehicleBuilder.Advice.WING_TOO_FAR_FORWARD, VehicleBuilder.advice(bad.vehicle, bad.mass, bad.drag));
        assertTrue(good.vehicle.stability(good.body).pitchStable() && !bad.vehicle.stability(bad.body).pitchStable());
        double[] worst = new double[2];
        VehicleBuilderTest.Craft[] both = {good, bad};
        for (int k = 0; k < 2; k++) {
            VehicleBuilderTest.Craft c = both[k];
            c.body.moveTo(new BodyState(new Vector3d(0, 200, 0), new Quaterniond(), new Vector3d(c.vehicle.axes().forward()).mul(40), new Vector3d()));
            for (int i = 0; i < 200; i++) {
                c.run(0, 0, 1, 0.05);
                worst[k] = Math.max(worst[k], Math.abs(c.vehicle.instruments().pitchDegrees()));
            }
        }
        assertTrue(worst[0] < 15 && worst[1] > 2 * worst[0] && worst[1] > 20, worst[0] + " / " + worst[1]);
    }

    /** Solta o manche, corta o motor e confere o toque na pista. */
    private static void land(VehicleBuilderTest.Craft c) {
        boolean stalled = false;
        double touch = Double.NaN;
        for (int i = 0; i < 4000 && !(c.vehicle.grounded() && Math.abs(c.speed()) < 0.5); i++) {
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
        c.run(0, 0, 0, 8);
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

    /** Jato pequeno: fuselagem de 1 x 2 x 13, asa de 11 blocos e um motor na cauda. */
    static VehicleBuilderTest.Craft jet(Face intake) {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        cabin(c);
        for (int x = -1; x <= 1; x++) { // bico e cauda inclinados
            c.slope(x, 2, 0).slope(x, 3, 1).slope(x, 4, 2).slope(x, 4, 11).slope(x, 3, 12);
            c.remove(x, 4, 12);
        }
        c.plain(90, 0, 2, 5); // tanque
        for (int side : new int[] {-1, 1}) {
            c.rod(side, 1, 10);
            for (int i = 2; i <= 9; i++) {
                for (int z = 6 + i / 3; z <= 9; z++) {
                    c.wing(Kind.WING, false, side * i, 1, z);
                }
                c.wing(Kind.CONTROL_SURFACE, false, side * i, 1, 10);
            }
            c.put(VehicleBlock.jet(EngineSize.JET, intake), 420, side * 2, 3, 11);
            c.gear(3 * side, 0, 9);
        }
        tail(c, 4);
        c.gear(0, 0, 1);
        return c.ready(new GridPos(0, 2, 2), 0);
    }

    /**
     * Cargueiro: fuselagem de 5 x 5 x 30, asa alta de 37 blocos e quatro turbofans embaixo dela.
     *
     * @param cargo kg no porao
     */
    static VehicleBuilderTest.Craft freighter(double cargo) {
        VehicleBuilderTest.Craft c = new VehicleBuilderTest.Craft();
        for (int z = 0; z < 30; z++) {
            int nose = Math.min(4, z + 1);
            for (int x = -2; x <= 2; x++) {
                for (int y = 1; y <= 1 + nose; y++) {
                    if (Math.abs(x) == 2 || y == 1 || y == 1 + nose || z == 29) {
                        if (x == 0 && y == 1 + nose && z >= 3) {
                            c.rod(x, y, z);
                        } else {
                            c.plain(10, x, y, z);
                        }
                    }
                }
            }
        }
        c.put(VehicleBlock.of(Kind.COCKPIT), 40, 0, 3, 3).plain(15, 0, 3, 4).rod(0, 4, 3);
        for (int i = 0; i < 8; i++) {
            c.plain(cargo / 8, i % 2 == 0 ? -1 : 1, 2, 11 + i / 2);
        }
        for (int side : new int[] {-1, 1}) {
            c.rod(side, 5, 17).rod(2 * side, 5, 17);
            for (int i = 3; i <= 18; i++) {
                for (int z = 12 + i / 6; z <= 16; z++) {
                    c.wing(Kind.WING, false, side * i, 5, z);
                }
                c.wing(Kind.CONTROL_SURFACE, false, side * i, 5, 17);
            }
            for (int i : new int[] {6, 11}) {
                c.frame(side * i, 4, 13 + i / 6).put(VehicleBlock.jet(EngineSize.TURBOFAN, Face.NORTH), 1500, side * i, 3, 13 + i / 6);
            }
            for (int z : new int[] {15, 17}) {
                c.gear(side * 2, 0, z);
            }
            for (int i = 1; i <= 7; i++) {
                c.wing(Kind.WING, false, side * i, 5, 31);
                c.wing(Kind.CONTROL_SURFACE, false, side * i, 5, 32).wing(Kind.CONTROL_SURFACE, false, side * i, 5, 33);
            }
        }
        for (int z = 30; z <= 33; z++) {
            c.rod(0, 5, z);
        }
        for (int y = 6; y <= 10; y++) {
            for (int z = 30; z <= 32; z++) {
                c.wing(Kind.WING, true, 0, y, z);
            }
            c.wing(Kind.CONTROL_SURFACE, true, 0, y, 33);
        }
        c.gear(0, 0, 2);
        return c.ready(new GridPos(0, 3, 4), 0);
    }

    /** O jato pequeno passa dos 180 km/h, segura a altura, vira e pousa; virado para tras, o jogo avisa ao montar. */
    @Test
    void theSmallJetFlies() {
        VehicleBuilderTest.Craft c = jet(Face.NORTH);
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        assertEquals(VehicleBuilder.Advice.JET_BACKWARDS, VehicleBuilder.advice(jet(Face.SOUTH).vehicle, c.mass, c.drag));
        fly(c, 14, 4, 50);
    }

    /** O cargueiro de 22 toneladas, com quatro turbofans, faz o mesmo voo a mais de 250 km/h. */
    @Test
    void theFreighterFlies() {
        VehicleBuilderTest.Craft c = freighter(8000);
        assertEquals(VehicleBuilder.Advice.NONE, VehicleBuilder.advice(c.vehicle, c.mass, c.drag));
        assertTrue(c.mass.massKg() > 20_000, "" + c.mass.massKg());
        fly(c, 15, 6, 70);
    }

    private static void fly(VehicleBuilderTest.Craft c, double run, double climb, double cruise) {
        c.run(0, 0, 0, 3);
        c.run(0, 0, 1, run);
        c.run(-1, 0, 1, climb);
        c.vehicle.toggleGear();
        c.run(0, 0, 1, 25);
        double high = c.body.position().y();
        assertTrue(high > 25 && c.speed() > cruise, high + " m, " + c.speed() + " m/s");
        double h = c.vehicle.instruments().headingDegrees();
        c.run(0, 1, 0, 3);
        c.run(0, 0, 0, 12);
        double turned = Math.IEEEremainder(c.vehicle.instruments().headingDegrees() - h, 360);
        assertTrue(turned > 8 && Math.abs(c.vehicle.instruments().rollDegrees()) < 8 && Math.abs(c.body.position().y() - high) < 10, turned + ", " + high + ", " + c.vehicle.instruments());
        c.vehicle.nextFlaps();
        c.vehicle.nextFlaps();
        c.vehicle.toggleGear();
        land(c);
    }

    /** O reversor encurta a parada. */
    @Test
    void reverseThrustHelpsTheBrakes() {
        double[] stopped = new double[2];
        for (int i = 0; i < 2; i++) {
            VehicleBuilderTest.Craft c = freighter(8000);
            c.run(0, 0, 1, 12);
            for (int k = 0; k < 600 && c.speed() > 10; k++) {
                c.run(0, 0, -1, 0.05, i == 0 ? 0.0 : VehicleBuilder.installedWatts(c.blocks));
                stopped[i] += c.speed() < 45 ? 0.05 : 0.0;
            }
        }
        assertTrue(stopped[1] < 0.9 * stopped[0], stopped[0] + " s sem, " + stopped[1] + " s com");
    }
}
