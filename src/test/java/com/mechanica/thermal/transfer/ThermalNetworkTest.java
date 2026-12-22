package com.mechanica.thermal.transfer;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.electrical.ElectricalNodeSpec;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.math.Integrators;
import com.mechanica.thermal.ThermalEvent;
import com.mechanica.thermal.ThermalMath;
import com.mechanica.thermal.ThermalSnapshot;
import com.mechanica.thermal.ThermalSpec;
import com.mechanica.thermal.ThermalStatus;
import com.mechanica.thermal.ThermalSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ThermalNetworkTest {
    private static final double AMB = 300.0;
    private static final SurfaceExchange NONE = SurfaceExchange.ADIABATIC;

    private static SurfaceExchange linear(double g) {
        return new SurfaceExchange(g, 0.0, Double.POSITIVE_INFINITY);
    }

    @Test
    void twoBodiesFollowTheAnalyticSolutionAndMeetAtEquilibrium() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int hot = n.addBody(1000, NONE, 500, AMB, 0);
        int cold = n.addBody(3000, NONE, 300, AMB, 0);
        int link = n.link(hot, cold, 10);
        assertEquals(2000.0, n.linkFlowWatts(link, hot), 1e-9);
        assertEquals(-2000.0, n.linkFlowWatts(link, cold), 1e-9);
        double rate = 10.0 * (1.0 / 1000 + 1.0 / 3000);
        for (int s = 1; s <= 100; s++) {
            n.advance(1.0);
            double diff = 200.0 * Math.exp(-rate * s);
            assertEquals(350.0 + 0.75 * diff, n.temperature(hot), 0.01);
            assertEquals(350.0 - 0.25 * diff, n.temperature(cold), 0.01);
        }
        n.advance(5000);
        assertEquals(350.0, n.temperature(hot), 0.02);
        assertEquals(350.0, n.temperature(cold), 0.02);
        assertEquals(0, n.activeClusterCount());
    }

    @Test
    void singleLinearBodyAgreesWithModule21() {
        ThermalSpec spec = new ThermalSpec(1000, 10);
        ThermalSystem s = new ThermalSystem();
        ThermalNetwork n = new ThermalNetwork(20_000);
        int a = s.add(spec, AMB, AMB, 500);
        int b = n.addBody(1000, SurfaceExchange.linear(spec), AMB, AMB, 500);
        s.addThreshold(a, 340);
        n.addThreshold(b, 340);
        List<ThermalEvent> ea = new ArrayList<>();
        List<ThermalEvent> eb = new ArrayList<>();
        for (int i = 1; i <= 60; i++) {
            ea.addAll(s.advanceTo(i * 5.0));
            eb.addAll(n.advance(5.0));
            assertEquals(s.temperature(a), n.temperature(b), 1e-9);
        }
        assertEquals(1, ea.size());
        assertEquals(1, eb.size());
        assertEquals(ea.get(0).timeSeconds(), eb.get(0).timeSeconds(), 1e-9);
        assertTrue(eb.get(0).rising());
    }

    @Test
    void radiatingBodyAgreesWithRungeKutta() {
        SurfaceExchange x = SurfaceExchange.of(1.0, ConvectionMode.STILL_AIR, SurfaceFinish.OXIDIZED_METAL);
        ThermalNetwork n = new ThermalNetwork(20_000);
        int id = n.addBody(50_000, x, 1200, AMB, 1000);
        double y = 1200;
        for (int i = 0; i < 600; i++) {
            for (int k = 0; k < 10; k++) {
                y = Integrators.rk4((t, v) -> (1000 - x.heatLoss(v, AMB)) / 50_000, 0, y, 0.1);
            }
            n.advance(1.0);
            assertEquals(y, n.temperature(id), 0.05);
        }
        // regime: o que entra sai
        n.advance(1e6);
        assertEquals(1000.0, n.ambientLossWatts(id), 1.0);
    }

    @Test
    void hugeStepsStayStable() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        SurfaceExchange x = SurfaceExchange.of(0.01, ConvectionMode.FLOWING_WATER, SurfaceFinish.MATTE);
        int tiny = n.addBody(0.5, x, 1500, AMB, 0); // tau de milissegundos
        int big = n.addBody(1e6, NONE, 280, AMB, 0);
        n.link(tiny, big, 50);
        for (int i = 0; i < 50; i++) {
            n.advance(20.0);
            assertTrue(n.temperature(tiny) >= 280 && n.temperature(tiny) <= 1500);
            assertTrue(n.temperature(big) >= 280 && n.temperature(big) <= AMB + 1);
        }
    }

    @Test
    void randomNetworksConserveEnergyAndNeverCreateExtremes() {
        Random r = new Random(22);
        for (int trial = 0; trial < 30; trial++) {
            ThermalNetwork n = new ThermalNetwork(20_000);
            int count = 2 + r.nextInt(20);
            boolean powered = trial % 2 == 0;
            int[] id = new int[count];
            double[] c = new double[count];
            double[] start = new double[count];
            for (int i = 0; i < count; i++) {
                c[i] = Math.pow(10, 2 + 3 * r.nextDouble());
                start[i] = 250 + 1000 * r.nextDouble();
                SurfaceExchange x = switch (r.nextInt(3)) {
                    case 0 -> NONE;
                    case 1 -> linear(20 * r.nextDouble());
                    default -> SurfaceExchange.of(r.nextDouble(), ConvectionMode.STILL_AIR, SurfaceFinish.MATTE)
                            .insulated(1.0, List.of(new InsulationLayer(0.5, 0.05)));
                };
                id[i] = n.addBody(c[i], x, start[i], AMB, powered ? 2000 * r.nextDouble() : 0);
                if (i > 0) {
                    n.link(id[i], id[r.nextInt(i)], 0.1 + 50 * r.nextDouble());
                }
            }
            n.link(id[0], id[count - 1], 5); // malha (ou ligacao em paralelo)
            int lava = n.addReservoir(1300);
            n.link(lava, id[0], 3);
            for (int s = 0; s < 40; s++) {
                n.advance(0.05 + 20 * r.nextDouble());
                for (int b : id) {
                    assertTrue(n.temperature(b) >= 250 - 1e-9);
                    assertTrue(powered || n.temperature(b) <= 1300 + 1e-9);
                }
            }
            double stored = 0;
            double scale = 0;
            for (int i = 0; i < count; i++) {
                stored += c[i] * (n.temperature(id[i]) - start[i]);
                scale += c[i] * 1000;
            }
            assertEquals(n.suppliedJoules() - n.lostJoules(), stored, 1e-9 * scale);
        }
    }

    @Test
    void steadyWallHasALinearProfile() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int furnace = n.addReservoir(1000);
        int air = n.addReservoir(300);
        int[] wall = new int[6];
        for (int i = 0; i < 6; i++) {
            wall[i] = n.addBody(2000, NONE, 300, AMB, 0);
            if (i > 0) {
                n.link(wall[i - 1], wall[i], 7);
            }
        }
        n.link(furnace, wall[0], 7);
        int exit = n.link(wall[5], air, 7);
        n.advance(1e5);
        for (int i = 0; i < 6; i++) {
            assertEquals(1000 - 100.0 * (i + 1), n.temperature(wall[i]), 0.02);
        }
        assertEquals(700.0, n.linkFlowWatts(exit, wall[5]), 0.2);
        ThermalClusterReport rep = n.report(wall[0]);
        assertTrue(rep.settled());
        assertEquals(6, rep.bodies());
        assertEquals(0.0, rep.storageRateWatts(), 0.5);
    }

    @Test
    void materialsDecideHowFastHeatCrosses() {
        double[] far = new double[2];
        var mats = List.of(HeatTransferTest.COPPER, HeatTransferTest.WOOD);
        for (int m = 0; m < 2; m++) {
            ThermalNetwork n = new ThermalNetwork(20_000);
            int lava = n.addReservoir(1300);
            double g = HeatTransferMath.betweenBodies(mats.get(m), 0.5, mats.get(m), 0.5, 1.0);
            int prev = lava;
            for (int i = 0; i < 4; i++) {
                int b = n.addBody(mats.get(m).volumetricHeatCapacity(), NONE, AMB, AMB, 0);
                n.link(prev, b, g);
                prev = b;
            }
            n.advance(3 * 3600.0);
            far[m] = n.temperature(prev);
        }
        assertTrue(far[0] > AMB + 20, "cobre: " + far[0]);
        assertTrue(far[1] < AMB + 0.1, "madeira: " + far[1]);
    }

    @Test
    void insulationKeepsHeatAndForcedCoolingRemovesIt() {
        SurfaceExchange air = SurfaceExchange.of(6, ConvectionMode.STILL_AIR, SurfaceFinish.MATTE);
        SurfaceExchange[] options = {air.insulated(6, List.of(new InsulationLayer(0.17, 0.2))), air,
                SurfaceExchange.of(6, ConvectionMode.FORCED_AIR, SurfaceFinish.MATTE),
                SurfaceExchange.of(6, ConvectionMode.FLOWING_WATER, SurfaceFinish.MATTE)};
        double last = Double.POSITIVE_INFINITY;
        for (SurfaceExchange x : options) {
            ThermalNetwork n = new ThermalNetwork(20_000);
            int id = n.addBody(1e5, x, AMB, AMB, 5000);
            n.advance(1e7);
            assertTrue(n.temperature(id) < last);
            last = n.temperature(id);
        }
        assertTrue(last < AMB + 1);
    }

    @Test
    void coolantCircuitHoldsAMachineBelowItsLimit() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int machine = n.addBody(1e5, linear(5), AMB, AMB, 20_000);
        n.advance(1e6);
        assertEquals(AMB + 4000, n.temperature(machine), 0.1);
        int water = n.addReservoir(290);
        int pipe = n.link(water, machine, HeatTransferMath.coolantStream(0.2, 4186, 400));
        n.advance(1e6);
        assertTrue(n.temperature(machine) < 360, "" + n.temperature(machine));
        n.setLinkConductance(pipe, HeatTransferMath.coolantStream(0.02, 4186, 400)); // vazao caiu
        n.advance(1e6);
        assertTrue(n.temperature(machine) > 500);
    }

    @Test
    void settledClustersCostNothingAndWakeOnChange() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int first = 0;
        for (int i = 0; i < 5000; i++) {
            int a = n.addBody(1000, linear(5), AMB, AMB, 0);
            int b = n.addBody(1000, linear(5), AMB, AMB, 0);
            n.link(a, b, 10);
            first = i == 0 ? a : first;
        }
        n.advance(0.05);
        assertEquals(0, n.activeClusterCount());
        long rebuilds = n.rebuildCount();
        long t0 = System.nanoTime();
        for (int i = 0; i < 2000; i++) {
            n.advance(0.05);
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertEquals(rebuilds, n.rebuildCount());
        assertTrue(ms < 2000, "10 000 corpos parados, 2000 ticks: " + ms + " ms");
        n.setHeatPower(first, 100);
        assertEquals(1, n.activeClusterCount());
        assertEquals(rebuilds + 1, n.rebuildCount()); // so o agrupamento afetado
        for (int i = 0; i < 100; i++) {
            n.advance(100);
        }
        assertEquals(0, n.activeClusterCount());
        assertEquals(n.suppliedJoules() - n.lostJoules(),
                1000 * (n.temperature(first) + n.temperature(first + 1) - 2 * AMB), 1.0);
    }

    @Test
    void isolatedBodyWithASourceNeverSettles() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int a = n.addBody(1000, NONE, AMB, AMB, 100);
        int b = n.addBody(1000, NONE, AMB, AMB, 0);
        n.link(a, b, 10);
        n.advance(1000);
        n.advance(1000);
        assertEquals(1, n.activeClusterCount());
        assertEquals(2 * AMB + 200, n.temperature(a) + n.temperature(b), 1e-6);
    }

    @Test
    void breakingALinkSplitsTheClusterAndReservoirsDoNotJoinThem() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int a = n.addBody(1000, NONE, 600, AMB, 0);
        int b = n.addBody(1000, NONE, 300, AMB, 0);
        int link = n.link(a, b, 10);
        assertEquals(2, n.report(a).bodies());
        long v = n.topologyVersion();
        n.removeLink(link);
        assertTrue(n.topologyVersion() > v);
        n.advance(1000);
        assertEquals(600.0, n.temperature(a), 0.0);
        int lava = n.addReservoir(1300);
        n.link(a, lava, 1);
        n.link(b, lava, 1);
        assertEquals(1, n.report(a).bodies());
        n.advance(100);
        assertEquals(1300 - 700 * Math.exp(-0.1), n.temperature(a), 1e-6);
        n.setReservoirTemperature(lava, 300);
        n.advance(1e5);
        assertEquals(300, n.temperature(a), 0.02);
        n.removeReservoir(lava);
        n.removeBody(b);
        assertEquals(1, n.nodeCount());
        n.advance(1);
        assertThrows(IllegalArgumentException.class, () -> n.temperature(b));
        assertThrows(IllegalArgumentException.class, () -> n.removeLink(link));
    }

    @Test
    void removingAMiddleBodyKeepsTheOthersWorking() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int a = n.addBody(1000, linear(1), 600, AMB, 0);
        int b = n.addBody(1000, linear(1), 300, AMB, 0);
        int c = n.addBody(1000, linear(1), 300, AMB, 0);
        n.link(a, b, 10);
        n.link(b, c, 10);
        n.advance(10);
        n.removeBody(b);
        double ta = n.temperature(a);
        n.advance(100);
        assertEquals(AMB + (ta - AMB) * Math.exp(-0.1), n.temperature(a), 1e-9);
        assertEquals(1, n.report(c).bodies());
    }

    @Test
    void thresholdsFireInCoupledClustersCloseToTheExactTime() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int hot = n.addBody(1000, NONE, 500, AMB, 0);
        int cold = n.addBody(3000, NONE, 300, AMB, 0);
        n.link(hot, cold, 10);
        n.addThreshold(hot, 400); // 350 + 150 e^(-rt) = 400
        n.addThreshold(cold, 330); // 350 - 50 e^(-rt) = 330
        double rate = 10.0 * (1.0 / 1000 + 1.0 / 3000);
        List<ThermalEvent> ev = n.advance(500);
        assertEquals(2, ev.size());
        assertEquals(cold, ev.get(0).bodyId());
        assertTrue(ev.get(0).rising());
        assertEquals(Math.log(50.0 / 20.0) / rate, ev.get(0).timeSeconds(), 0.05);
        assertFalse(ev.get(1).rising());
        assertEquals(Math.log(3.0) / rate, ev.get(1).timeSeconds(), 0.05);
        n.addHeat(hot, 100_000);
        List<ThermalEvent> jump = n.advance(0);
        assertEquals(1, jump.size());
        assertTrue(jump.get(0).rising());
    }

    @Test
    void largeClusterUsesTheIterativeSolverAndConserves() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int side = 20;
        int[] id = new int[side * side];
        for (int i = 0; i < id.length; i++) {
            id[i] = n.addBody(5000, i % 7 == 0 ? SurfaceExchange.of(1, ConvectionMode.STILL_AIR, SurfaceFinish.MATTE) : NONE,
                    i == 0 ? 1500 : AMB, AMB, i == id.length - 1 ? 3000 : 0);
            if (i % side > 0) {
                n.link(id[i], id[i - 1], 80);
            }
            if (i >= side) {
                n.link(id[i], id[i - side], 80);
            }
        }
        long t0 = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            n.advance(1.0);
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        double stored = 0;
        for (int i = 0; i < id.length; i++) {
            stored += 5000 * (n.temperature(id[i]) - (i == 0 ? 1500 : AMB));
        }
        assertEquals(400, n.report(id[0]).bodies());
        assertEquals(n.suppliedJoules() - n.lostJoules(), stored, 1.0);
        assertTrue(ms < 20_000, "400 corpos acoplados, 100 s: " + ms + " ms");
    }

    @Test
    void restoreCoolsForTheUnloadedTime() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int id = n.addBody(1000, linear(10), 400, AMB, 0);
        ThermalSnapshot snap = n.snapshot(id);
        n.removeBody(id);
        n.advance(100);
        int back = n.restoreBody(1000, linear(10), snap, AMB);
        assertEquals(ThermalMath.temperatureAfter(new ThermalSpec(1000, 10), 400, AMB, 0, 100), n.temperature(back), 1e-9);
        int future = n.restoreBody(1000, linear(10), new ThermalSnapshot(350, 1e9), AMB);
        assertEquals(350.0, n.temperature(future), 0.0);
        n.addBody(1000, linear(10), 400, AMB, 0);
        n.advance(1e6);
        SurfaceExchange radiating = SurfaceExchange.of(1, ConvectionMode.STILL_AIR, SurfaceFinish.MATTE);
        int old = n.restoreBody(1000, radiating, new ThermalSnapshot(1500, 0), AMB);
        assertEquals(AMB, n.temperature(old), 0.05); // muito tempo depois, frio
    }

    @Test
    void cableLossesFromTheElectricalNetworkHeatTheCable() {
        ElectricalNetwork grid = new ElectricalNetwork(10);
        int source = grid.addNode(ElectricalNodeSpec.source(new SourceModel(100, 0.01)));
        int load = grid.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(1.0)));
        double length = 10;
        double section = 1e-5; // 10 mm²
        grid.connect(source, load, CableSpec.of(length, section, HeatTransferTest.COPPER.electricalConductivity(), 500));
        double surface = length * 2 * Math.sqrt(Math.PI * section);
        double limit = HeatTransferTest.COPPER.maxOperatingTemperature();
        ThermalNetwork heat = new ThermalNetwork(10);
        int cable = heat.addBody(HeatTransferTest.COPPER.volumetricHeatCapacity() * length * section,
                SurfaceExchange.of(surface, ConvectionMode.STILL_AIR, SurfaceFinish.OXIDIZED_METAL), AMB, AMB, 0);
        heat.addThreshold(cable, limit);
        grid.solve();
        heat.setHeatPower(cable, grid.cableState(source, load).lossWatts());
        assertTrue(heat.advance(1e5).isEmpty());
        double normal = heat.temperature(cable);
        assertTrue(normal > AMB + 1 && normal < limit, "" + normal);
        grid.setLoad(load, ElectricalLoad.resistive(0.1)); // corrente ~9 vezes maior
        grid.solve();
        heat.setHeatPower(cable, grid.cableState(source, load).lossWatts());
        List<ThermalEvent> alarm = heat.advance(1e5);
        assertEquals(1, alarm.size()); // ultrapassou a maxima do cobre
        assertEquals(ThermalStatus.OVERHEATED, ThermalStatus.classify(heat.temperature(cable), limit));
    }

    @Test
    void respectsTheBodyLimit() {
        ThermalNetwork n = new ThermalNetwork(1);
        int a = n.addBody(1, NONE, AMB, AMB, 0);
        assertThrows(IllegalStateException.class, () -> n.addBody(1, NONE, AMB, AMB, 0));
        n.removeBody(a);
        n.addBody(1, NONE, AMB, AMB, 0);
        assertThrows(IllegalArgumentException.class, () -> new ThermalNetwork(0));
    }

    @Test
    void rejectsInvalidInputs() {
        ThermalNetwork n = new ThermalNetwork(20_000);
        int a = n.addBody(1000, NONE, AMB, AMB, 0);
        int r1 = n.addReservoir(500);
        int r2 = n.addReservoir(600);
        assertThrows(IllegalArgumentException.class, () -> n.addBody(0, NONE, AMB, AMB, 0));
        assertThrows(IllegalArgumentException.class, () -> n.addBody(1, null, AMB, AMB, 0));
        assertThrows(IllegalArgumentException.class, () -> n.addBody(1, NONE, AMB, AMB, -1));
        assertThrows(IllegalArgumentException.class, () -> n.link(a, a, 1));
        assertThrows(IllegalArgumentException.class, () -> n.link(a, 999, 1));
        assertThrows(IllegalArgumentException.class, () -> n.link(r1, r2, 1));
        assertThrows(IllegalArgumentException.class, () -> n.link(a, r1, 0));
        assertThrows(IllegalArgumentException.class, () -> n.addHeat(a, -1e9));
        assertThrows(IllegalArgumentException.class, () -> n.advance(-1));
        assertThrows(IllegalArgumentException.class, () -> n.setAmbient(a, 0));
        assertEquals(AMB, n.temperature(a), 0.0);
        n.advance(1); // as entradas recusadas nao corromperam a rede
    }
}
