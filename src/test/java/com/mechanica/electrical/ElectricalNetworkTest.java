package com.mechanica.electrical;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.NetworkDomain;
import com.mechanica.physics.electrical.CircuitSolution;
import com.mechanica.physics.electrical.SeriesCircuit;
import com.mechanica.physics.electrical.SourceModel;
import org.junit.jupiter.api.Test;

class ElectricalNetworkTest {
    private static ElectricalNetwork net() {
        return new ElectricalNetwork(10_000);
    }

    private static CableSpec cable(double ohms) {
        return new CableSpec(ohms, 1000.0);
    }

    private static void near(double expected, double actual, double relTol, String ctx) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.max(Math.abs(expected), 1e-12), ctx + ": " + expected + " vs " + actual);
    }

    private static void assertBalance(ClusterReport r) {
        near(r.generatedWatts(), r.servedWatts() + r.cableLossWatts() + r.sourceLossWatts(), 1e-8, "balanco de energia");
    }

    @Test
    void singleLoopMatchesTheSeriesCircuitOfModule16() {
        ElectricalNetwork n = net();
        int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(4.5)));
        n.connect(s, l, cable(0.4));
        assertEquals(1, n.solve());
        CircuitSolution ref = SeriesCircuit.solveResistive(new SourceModel(12.0, 0.1), 0.4, 4.5);
        assertEquals(11.76, n.state(s).voltageVolts(), 1e-9);
        assertEquals(10.8, n.state(l).voltageVolts(), 1e-9);
        near(ref.currentAmperes(), n.state(s).sourceCurrentAmperes(), 1e-9, "corrente");
        near(ref.loadPowerWatts(), n.state(l).loadPowerWatts(), 1e-9, "potencia na carga");
        near(ref.sourcePowerWatts(), n.state(s).sourcePowerWatts(), 1e-9, "potencia da fonte");
        near(ref.lineLossWatts(), n.cableState(s, l).lossWatts(), 1e-9, "perda no cabo");
        assertEquals(2.4, n.cableState(s, l).currentAmperes(), 1e-9);
        assertEquals(-2.4, n.cableState(l, s).currentAmperes(), 1e-9); // sentido invertido
        ClusterReport r = n.report(l);
        assertEquals(ElectricalStatus.OK, r.status());
        near(ref.efficiency(), r.efficiency(), 1e-9, "eficiencia");
        assertBalance(r);
    }

    @Test
    void constantPowerLoadMatchesAndBrownsOutProportionally() {
        ElectricalNetwork n = net();
        int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(25.92)));
        n.connect(s, l, cable(0.4));
        n.solve();
        assertEquals(10.8, n.state(l).voltageVolts(), 1e-7);
        assertEquals(25.92, n.state(l).loadPowerWatts(), 1e-9);
        assertEquals(ElectricalStatus.OK, n.state(l).status());
        // pede 100 W; o maximo fisico e 72 W (E²/(4 Rs)): colapso, atende uma fracao
        n.setLoad(l, ElectricalLoad.constantPower(100.0));
        n.solve();
        ClusterReport r = n.report(l);
        assertEquals(ElectricalStatus.BROWNOUT, r.status());
        assertTrue(r.servedWatts() > 70.0 && r.servedWatts() < 72.0001, "atendido: " + r.servedWatts());
        assertTrue(r.servedFraction() < 0.73 && r.servedFraction() > 0.70);
        assertEquals(100.0, n.state(l).loadDemandWatts(), 1e-12);
        assertBalance(r);
    }

    @Test
    void symmetricMeshHasNoCurrentInTheBalancedBranch() {
        ElectricalNetwork n = net();
        int a = n.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 0.01)));
        int b = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(10.0)));
        int c = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(10.0)));
        n.connect(a, b, cable(1.0));
        n.connect(a, c, cable(1.0));
        n.connect(b, c, cable(1.0));
        n.solve();
        double i = 100.0 / (0.01 + 11.0 / 2.0);
        double va = 100.0 - 0.01 * i;
        assertEquals(va * 10.0 / 11.0, n.state(b).voltageVolts(), 1e-9);
        assertEquals(n.state(b).voltageVolts(), n.state(c).voltageVolts(), 1e-9);
        assertEquals(0.0, n.cableState(b, c).currentAmperes(), 1e-9);
        assertBalance(n.report(a));
    }

    @Test
    void twoSourcesShareTheLoad() {
        ElectricalNetwork n = net();
        int s1 = n.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 0.1)));
        int m = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(10.0)));
        int s2 = n.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 0.1)));
        n.connect(s1, m, cable(0.5));
        n.connect(m, s2, cable(0.5));
        n.solve();
        double vm = (2 * 100.0 / 0.6) / (2 / 0.6 + 1 / 10.0);
        assertEquals(vm, n.state(m).voltageVolts(), 1e-9);
        assertEquals((100.0 - vm) / 0.6, n.state(s1).sourceCurrentAmperes(), 1e-9);
        assertEquals(n.state(s1).sourceCurrentAmperes(), n.state(s2).sourceCurrentAmperes(), 1e-9);
        assertBalance(n.report(m));
    }

    @Test
    void sourcesWithDifferentEmfExchangeCurrent() {
        ElectricalNetwork n = net();
        int hi = n.addNode(ElectricalNodeSpec.source(new SourceModel(120.0, 0.2)));
        int lo = n.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 0.2)));
        n.connect(hi, lo, cable(0.6)); // sem carga: corrente de circulacao (120-100)/(0,2+0,6+0,2) = 20 A
        n.solve();
        assertEquals(20.0, n.state(hi).sourceCurrentAmperes(), 1e-9);
        assertEquals(-20.0, n.state(lo).sourceCurrentAmperes(), 1e-9); // absorve
        assertBalance(n.report(hi));
    }

    @Test
    void switchSplitsTheNetworkAndDeadSideHasNoVoltage() {
        ElectricalNetwork n = net();
        int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(4.5)));
        n.connect(s, l, cable(0.4));
        n.solve();
        long v = n.topologyVersion();
        n.setClosed(s, l, false);
        assertEquals(v + 1, n.topologyVersion());
        n.solve();
        assertEquals(ElectricalStatus.DEAD, n.state(l).status());
        assertEquals(0.0, n.state(l).voltageVolts());
        assertEquals(0.0, n.cableState(s, l).currentAmperes());
        assertEquals(12.0, n.state(s).voltageVolts(), 1e-9); // fonte a vazio
        assertEquals(0.0, n.state(s).sourceCurrentAmperes(), 1e-12);
        n.setClosed(s, l, true);
        n.solve();
        assertEquals(10.8, n.state(l).voltageVolts(), 1e-9);
        n.setClosed(s, l, true); // sem mudanca
        assertEquals(v + 2, n.topologyVersion());
    }

    @Test
    void clusterWithoutSourceIsDeadAndReportsDemand() {
        ElectricalNetwork n = net();
        int a = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(500.0)));
        int b = n.addNode(ElectricalNodeSpec.junction());
        n.connect(a, b, cable(1.0));
        n.solve();
        assertEquals(ElectricalStatus.DEAD, n.state(a).status());
        assertEquals(0.0, n.state(a).loadPowerWatts());
        assertEquals(500.0, n.report(b).demandWatts(), 1e-12);
    }

    @Test
    void onlyAffectedClustersAreRecomputed() {
        ElectricalNetwork n = net();
        int s1 = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int l1 = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(4.5)));
        int s2 = n.addNode(ElectricalNodeSpec.source(new SourceModel(24.0, 0.1)));
        int l2 = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(9.0)));
        n.connect(s1, l1, cable(0.4));
        n.connect(s2, l2, cable(0.4));
        assertEquals(2, n.solve());
        NodeElectricalState first = n.state(l1);
        assertEquals(0, n.solve());
        long topo = n.topologyVersion();
        n.setLoad(l2, ElectricalLoad.resistive(3.0));
        assertEquals(topo, n.topologyVersion()); // parametro nao muda a topologia
        assertThrows(IllegalStateException.class, () -> n.state(l2));
        assertEquals(1, n.solve());
        assertSame(first, n.state(l1)); // o outro agrupamento nao foi recalculado
        assertEquals(3, n.clusterSolveCount());
    }

    @Test
    void overloadedCablesAreFlagged() {
        ElectricalNetwork n = net();
        int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(4.5)));
        n.connect(s, l, new CableSpec(0.4, 2.0)); // 2,4 A em um cabo de 2 A
        n.solve();
        CableState c = n.cableState(s, l);
        assertTrue(c.overloaded());
        assertEquals(1.2, c.loadingFraction(), 1e-9);
        n.setLoad(l, ElectricalLoad.resistive(9.0));
        n.solve();
        assertFalse(n.cableState(s, l).overloaded());
    }

    @Test
    void conservationHoldsForMixedMeshWithBrownout() {
        for (double demand : new double[] {50.0, 400.0, 20000.0}) { // do folgado ao colapso
            ElectricalNetwork n = net();
            int s1 = n.addNode(ElectricalNodeSpec.source(new SourceModel(230.0, 0.2)));
            int s2 = n.addNode(ElectricalNodeSpec.source(new SourceModel(225.0, 0.3)));
            int j = n.addNode(ElectricalNodeSpec.junction());
            int m1 = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(demand)));
            int m2 = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(demand / 2)));
            int r1 = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(60.0)));
            n.connect(s1, j, cable(0.8));
            n.connect(s2, j, cable(1.1));
            n.connect(j, m1, cable(0.5));
            n.connect(j, m2, cable(0.7));
            n.connect(m1, r1, cable(0.3));
            n.connect(s1, s2, cable(2.0));
            n.solve();
            ClusterReport r = n.report(j);
            assertBalance(r);
            assertTrue(r.servedFraction() > 0.0 && r.servedFraction() <= 1.0);
            if (demand >= 20000.0) {
                assertEquals(ElectricalStatus.BROWNOUT, r.status());
            } else {
                assertEquals(ElectricalStatus.OK, r.status());
                assertEquals(demand, n.state(m1).loadPowerWatts(), 1e-6 * demand);
            }
            // lei de Kirchhoff: a soma das correntes de um no (juncao) e zero
            double sum = n.cableState(j, s1).currentAmperes() + n.cableState(j, s2).currentAmperes()
                    + n.cableState(j, m1).currentAmperes() + n.cableState(j, m2).currentAmperes();
            assertEquals(0.0, sum, 1e-8);
        }
    }

    @Test
    void longChainUsesTheIterativeSolverAndMatchesTheClosedForm() {
        ElectricalNetwork n = net();
        int prev = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int first = prev;
        for (int i = 0; i < 299; i++) {
            int next = n.addNode(ElectricalNodeSpec.junction());
            n.connect(prev, next, cable(0.01));
            prev = next;
        }
        int load = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(5.0)));
        n.connect(prev, load, cable(0.01));
        long t0 = System.nanoTime();
        n.solve();
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(ms < 3000, "demorou " + ms + " ms");
        double total = 0.1 + 300 * 0.01 + 5.0; // 300 cabos
        double i = 12.0 / total;
        near(i * 5.0, n.state(load).voltageVolts(), 1e-6, "tensao na carga");
        near(i, n.state(first).sourceCurrentAmperes(), 1e-6, "corrente");
        assertBalance(n.report(load));
    }

    @Test
    void voltageDropsMonotonicallyAlongALoadedLine() {
        ElectricalNetwork n = net();
        int[] ids = new int[20];
        ids[0] = n.addNode(ElectricalNodeSpec.source(new SourceModel(230.0, 0.05)));
        for (int i = 1; i < 20; i++) {
            ids[i] = n.addNode(i == 19 ? ElectricalNodeSpec.load(ElectricalLoad.constantPower(3000.0)) : ElectricalNodeSpec.junction());
            n.connect(ids[i - 1], ids[i], cable(0.05));
        }
        n.solve();
        double prev = Double.MAX_VALUE;
        for (int id : ids) {
            double v = n.state(id).voltageVolts();
            assertTrue(v < prev);
            prev = v;
        }
    }

    @Test
    void agreesWithModule16OnHighVersusLowVoltageTransmission() {
        for (double emf : new double[] {100.0, 1000.0}) {
            ElectricalNetwork n = net();
            int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(emf, 1e-6)));
            int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(1000.0)));
            n.connect(s, l, cable(1.0));
            n.solve();
            CircuitSolution ref = SeriesCircuit.solveConstantPower(new SourceModel(emf, 1e-6), 1.0, 1000.0);
            near(ref.lineLossWatts(), n.cableState(s, l).lossWatts(), 1e-6, "perda a " + emf + " V");
            near(ref.loadVoltageVolts(), n.state(l).voltageVolts(), 1e-6, "tensao a " + emf + " V");
        }
    }

    @Test
    void cableFromMaterialUsesTheConductivityOfModule07() {
        CableSpec c = CableSpec.of(100.0, 1e-6, 5.96e7, 10.0);
        assertEquals(1.6779, c.resistanceOhms(), 1e-4);
        assertEquals(CableSpec.MIN_RESISTANCE, CableSpec.of(0.0, 1e-6, 5.96e7, 10.0).resistanceOhms(), 0.0);
    }

    @Test
    void removalAndDisconnectUpdateNeighbours() {
        ElectricalNetwork n = net();
        int s = n.addNode(ElectricalNodeSpec.source(new SourceModel(12.0, 0.1)));
        int j = n.addNode(ElectricalNodeSpec.junction());
        int l = n.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(4.5)));
        n.connect(s, j, cable(0.2));
        n.connect(j, l, cable(0.2));
        n.solve();
        assertEquals(12.0 * 4.5 / (0.1 + 0.4 + 4.5), n.state(l).voltageVolts(), 1e-9);
        n.removeNode(j);
        n.solve();
        assertEquals(ElectricalStatus.DEAD, n.state(l).status());
        assertThrows(IllegalArgumentException.class, () -> n.state(j));
        n.connect(s, l, cable(0.4));
        n.disconnect(s, l);
        n.solve();
        assertEquals(ElectricalStatus.DEAD, n.state(l).status());
    }

    @Test
    void contractLimitsAndValidation() {
        ElectricalNetwork n = new ElectricalNetwork(2);
        assertEquals(NetworkDomain.ELECTRICAL, n.domain());
        int a = n.addNode(ElectricalNodeSpec.junction());
        int b = n.addNode(ElectricalNodeSpec.junction());
        assertThrows(IllegalStateException.class, () -> n.addNode(ElectricalNodeSpec.junction()));
        assertEquals(2, n.nodeCount());
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, a, cable(1)));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, 99, cable(1)));
        n.connect(a, b, cable(1));
        assertThrows(IllegalArgumentException.class, () -> n.connect(b, a, cable(1)));
        assertThrows(IllegalArgumentException.class, () -> n.disconnect(a, 99));
        assertThrows(IllegalArgumentException.class, () -> n.setClosed(a, 99, true));
        assertThrows(IllegalArgumentException.class, () -> new CableSpec(0.0, 10.0));
        assertThrows(IllegalArgumentException.class, () -> new CableSpec(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ElectricalLoad(5.0, 100.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalLoad.resistive(0.0));
        assertThrows(IllegalArgumentException.class, () -> new ElectricalNetwork(0));
        assertEquals(0, new ElectricalNetwork(5).solve());
    }
}
