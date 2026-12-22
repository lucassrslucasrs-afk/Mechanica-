package com.mechanica.mechanical;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.NetworkDomain;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;
import org.junit.jupiter.api.Test;

class MechanicalNetworkTest {
    /** stall 10 N·m, 100 rad/s a vazio, nominal 4 N·m, rendimento 0,9, 1000 W de entrada nominais. */
    private static final TorqueSource MOTOR = new TorqueSource(10.0, 100.0, 4.0, 0.9, 1000.0);
    private static final double PIN = 10_000.0;

    private static MechanicalNetwork net() {
        return new MechanicalNetwork(10_000);
    }

    private static double totalPower(MechanicalNetwork n, int... ids) {
        double sum = 0;
        for (int id : ids) sum += n.state(id).powerWatts();
        return sum;
    }

    @Test
    void reducerMultipliesTorqueAndMatchesClosedForm() {
        // b = 0,1; rho = 0,5: omega_motor = 10 / (0,25 x 0,1 + 0,1) = 80 ; omega_carga = 40
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, Gearing.reducer(2.0));
        assertEquals(2, n.nodeCount() );
        assertEquals(1, n.solve());
        assertEquals(80.0, n.state(m).omega(), 1e-6);
        assertEquals(40.0, n.state(l).omega(), 1e-6);
        assertEquals(2.0, n.state(m).shaftTorque(), 1e-6);
        assertEquals(-4.0, n.state(l).shaftTorque(), 1e-6); // torque dobrado e oposto na carga
        assertEquals(0.0, totalPower(n, m, l), 1e-6);        // conservacao (transmissao ideal)
        assertEquals(ClusterStatus.NORMAL, n.state(l).status());
    }

    @Test
    void heavierLoadOverloadsTheMotor() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.4, 0)));
        n.connect(m, l, Gearing.reducer(2.0)); // omega = 10 / (0,1 + 0,1) = 50 ; T = 5 > 4
        n.solve();
        assertEquals(50.0, n.state(m).omega(), 1e-6);
        assertEquals(5.0, n.state(m).shaftTorque(), 1e-6);
        assertEquals(ClusterStatus.OVERLOAD, n.state(m).status());
        assertEquals(0.0, totalPower(n, m, l), 1e-6);
    }

    @Test
    void gearMeshReversesTheDirection() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(1.0, 0, 0)));
        n.connect(m, l, Gearing.gearMesh(20, 40)); // -0,5
        n.solve();
        assertEquals(95.0, n.state(m).omega(), 1e-6);
        assertEquals(-47.5, n.state(l).omega(), 1e-6);
        assertEquals(1.0, n.state(l).shaftTorque(), 1e-9);   // opoe-se a rotacao negativa
        assertEquals(-47.5, n.state(l).powerWatts(), 1e-6);
        assertEquals(0.0, totalPower(n, m, l), 1e-6);
    }

    @Test
    void commonRatios() {
        assertEquals(-0.5, Gearing.gearMesh(20, 40), 1e-15);
        assertEquals(0.5, Gearing.internalGearMesh(20, 40), 1e-15);
        assertEquals(2.0, Gearing.belt(0.2, 0.1), 1e-15);
        assertEquals(-2.0, Gearing.crossedBelt(0.2, 0.1), 1e-15);
        assertEquals(1.0, Gearing.coupling());
        assertEquals(0.25, Gearing.reducer(4.0), 1e-15);
        assertEquals(3.0, Gearing.multiplier(3.0), 1e-15);
        assertThrows(IllegalArgumentException.class, () -> Gearing.gearMesh(0, 10));
        assertThrows(IllegalArgumentException.class, () -> Gearing.reducer(-1));
    }

    @Test
    void twoMotorsShareTheLoad() {
        MechanicalNetwork n = net();
        int m1 = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int m2 = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.5, 0)));
        n.connect(m1, m2, Gearing.coupling());
        n.connect(m2, l, Gearing.coupling());
        n.solve();
        assertEquals(20.0 / 0.7, n.state(l).omega(), 1e-6); // 2 T0 / (b + 2 T0/wnl)
        assertEquals(n.state(m1).shaftTorque(), n.state(m2).shaftTorque(), 1e-9);
        assertEquals(0.0, totalPower(n, m1, m2, l), 1e-6);
    }

    @Test
    void sourceWithNegativeDriveSignSpinsTheOtherWay() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, -1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, Gearing.coupling());
        n.solve();
        assertEquals(-50.0, n.state(m).omega(), 1e-6); // 10 / (0,1 + 0,1)
        assertEquals(-50.0, n.state(l).omega(), 1e-6);
        assertEquals(0.0, totalPower(n, m, l), 1e-6);
    }

    @Test
    void inconsistentLoopsJamAndConsistentOnesRun() {
        MechanicalNetwork tri = net();
        int a = tri.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int b = tri.addNode(NodeSpec.passive());
        int c = tri.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        tri.connect(a, b, -1.0);
        tri.connect(b, c, -1.0);
        tri.connect(c, a, -1.0); // 3 engrenagens em triangulo: impossivel
        tri.solve();
        for (int id : new int[] {a, b, c}) {
            assertEquals(ClusterStatus.JAMMED, tri.state(id).status());
            assertEquals(0.0, tri.state(id).omega());
        }
        MechanicalNetwork ratios = net();
        int x = ratios.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int y = ratios.addNode(NodeSpec.passive());
        int z = ratios.addNode(NodeSpec.passive());
        ratios.connect(x, y, 2.0);
        ratios.connect(y, z, 2.0);
        ratios.connect(z, x, 2.0); // produto 8 != 1
        ratios.solve();
        assertEquals(ClusterStatus.JAMMED, ratios.state(x).status());

        MechanicalNetwork quad = net(); // 4 engrenagens em anel: consistente
        int[] g = new int[4];
        g[0] = quad.addNode(NodeSpec.source(MOTOR, PIN, 1));
        g[1] = quad.addNode(NodeSpec.passive());
        g[2] = quad.addNode(NodeSpec.passive());
        g[3] = quad.addNode(NodeSpec.load(new LoadProfile(0, 0.05, 0)));
        for (int i = 0; i < 4; i++) quad.connect(g[i], g[(i + 1) % 4], -1.0);
        quad.solve();
        double w = 10.0 / (0.05 + 0.1); // 66,667 rad/s; torque do motor 3,33 N·m < 4 nominal
        assertEquals(ClusterStatus.NORMAL, quad.state(g[0]).status());
        assertEquals(w, quad.state(g[0]).omega(), 1e-6);
        assertEquals(-w, quad.state(g[1]).omega(), 1e-6);
        assertEquals(w, quad.state(g[2]).omega(), 1e-6);
        assertEquals(-w, quad.state(g[3]).omega(), 1e-6);
    }

    @Test
    void clutchSplitsAndRejoinsTheNetwork() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, Gearing.coupling());
        n.solve();
        assertEquals(50.0, n.state(l).omega(), 1e-6);
        long v = n.topologyVersion();
        n.setEngaged(m, l, false);
        assertEquals(v + 1, n.topologyVersion());
        n.solve();
        assertEquals(ClusterStatus.IDLE, n.state(l).status());
        assertEquals(0.0, n.state(l).omega());
        assertEquals(100.0, n.state(m).omega(), 1e-9); // a vazio
        assertEquals(0.0, n.state(m).shaftTorque(), 1e-9);
        n.setEngaged(m, l, true);
        n.solve();
        assertEquals(50.0, n.state(l).omega(), 1e-6);
        n.setEngaged(m, l, true); // sem mudanca
        assertEquals(v + 2, n.topologyVersion());
    }

    @Test
    void onlyAffectedClustersAreRecomputed() {
        MechanicalNetwork n = net();
        int ma = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int la = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        int mb = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int lb = n.addNode(NodeSpec.load(new LoadProfile(0, 0.2, 0)));
        n.connect(ma, la, 1.0);
        n.connect(mb, lb, 1.0);
        assertEquals(2, n.solve());
        NodeState bBefore = n.state(lb);
        NodeState aBefore = n.state(la);
        assertEquals(0, n.solve()); // nada mudou
        long topo = n.topologyVersion();
        n.setLoad(la, new LoadProfile(0, 0.4, 0));
        assertEquals(topo, n.topologyVersion()); // parametro nao muda a topologia
        assertThrows(IllegalStateException.class, () -> n.state(la));
        assertEquals(1, n.solve());
        assertSame(bBefore, n.state(lb)); // o outro agrupamento nao foi recalculado
        assertNotSame(aBefore, n.state(la));
        assertTrue(n.state(la).omega() < aBefore.omega());
        assertEquals(3, n.clusterSolveCount());
    }

    @Test
    void removalAndDisconnectUpdateNeighbours() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        int p = n.addNode(NodeSpec.passive());
        n.connect(m, p, 1.0);
        n.connect(p, l, 1.0);
        n.solve();
        assertEquals(50.0, n.state(l).omega(), 1e-6);
        n.removeNode(p);
        assertEquals(2, n.nodeCount());
        n.solve();
        assertEquals(ClusterStatus.IDLE, n.state(l).status());
        assertEquals(100.0, n.state(m).omega(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> n.state(p));
        n.connect(m, l, 1.0);
        n.disconnect(m, l);
        n.solve();
        assertEquals(ClusterStatus.IDLE, n.state(l).status());
    }

    @Test
    void stalledUnpoweredAndIdle() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(12.0, 0, 0)));
        n.connect(m, l, 1.0);
        n.solve();
        assertEquals(ClusterStatus.STALLED, n.state(m).status());
        assertEquals(0.0, n.state(m).powerWatts());
        n.setLoad(l, new LoadProfile(0, 0.05, 0));
        n.setInputPower(m, 0.0);
        n.solve();
        assertEquals(ClusterStatus.UNPOWERED, n.state(l).status());
        assertEquals(0.0, n.state(l).omega());
        n.setInputPower(m, PIN);
        n.solve();
        assertEquals(ClusterStatus.NORMAL, n.state(l).status());
    }

    @Test
    void longChainsScaleAndKeepRatios() {
        MechanicalNetwork n = new MechanicalNetwork(10_000);
        int head = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int prev = head;
        for (int i = 0; i < 4000; i++) {
            int next = n.addNode(NodeSpec.passive());
            n.connect(prev, next, i % 2 == 0 ? 2.0 : 0.5);
            prev = next;
        }
        int tail = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(prev, tail, 1.0); // razao total = 1 (pares 2 x 0,5)
        long t0 = System.nanoTime();
        n.solve();
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertTrue(ms < 2000, "demorou " + ms + " ms");
        assertEquals(50.0, n.state(tail).omega(), 1e-6);
        assertEquals(50.0, n.state(head).omega(), 1e-6);
    }

    @Test
    void networkContractAndLimits() {
        MechanicalNetwork n = new MechanicalNetwork(2);
        assertEquals(NetworkDomain.MECHANICAL, n.domain());
        long v0 = n.topologyVersion();
        n.addNode(NodeSpec.passive());
        n.addNode(NodeSpec.passive());
        assertEquals(v0 + 2, n.topologyVersion());
        assertThrows(IllegalStateException.class, () -> n.addNode(NodeSpec.passive()));
        assertEquals(0, new MechanicalNetwork(5).solve());
    }

    @Test
    void rejectsInvalidOperations() {
        MechanicalNetwork n = net();
        int a = n.addNode(NodeSpec.passive());
        int b = n.addNode(NodeSpec.passive());
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, a, 1.0));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, b, 0.0));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, b, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, 99, 1.0));
        n.connect(a, b, 1.0);
        assertThrows(IllegalArgumentException.class, () -> n.connect(b, a, 2.0));
        assertThrows(IllegalArgumentException.class, () -> n.disconnect(a, 99));
        assertThrows(IllegalArgumentException.class, () -> n.setEngaged(a, 99, true));
        assertThrows(IllegalArgumentException.class, () -> n.removeNode(99));
        assertThrows(IllegalArgumentException.class, () -> new NodeSpec(null, -1.0, 1, null));
        assertThrows(IllegalArgumentException.class, () -> new NodeSpec(null, 0.0, 2, null));
        assertThrows(IllegalArgumentException.class, () -> new MechanicalNetwork(0));
    }
}
