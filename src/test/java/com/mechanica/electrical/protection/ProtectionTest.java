package com.mechanica.electrical.protection;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.electrical.ElectricalNodeSpec;
import com.mechanica.electrical.ElectricalStatus;
import com.mechanica.physics.electrical.SourceModel;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProtectionTest {
    private static final double DT = 0.01;

    /** Tempo ate disparar com corrente constante, em passos de DT (infinito se nao dispara em maxSeconds). */
    private static double timeToTrip(ProtectiveDevice d, double current, double maxSeconds) {
        double t = 0;
        while (t < maxSeconds) {
            t += DT;
            if (d.update(current, DT)) {
                return t;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    // ---------- elemento termico, fusivel e disjuntor ----------

    @Test
    void ratedCurrentNeverTripsAndOverloadFollowsTheInverseTimeCurve() {
        assertEquals(Double.POSITIVE_INFINITY, timeToTrip(new Fuse(10, 1000, 30), 10.0, 1000.0));
        assertEquals(Double.POSITIVE_INFINITY, timeToTrip(new Fuse(10, 1000, 30), -9.9, 1000.0));
        double prev = Double.POSITIVE_INFINITY;
        for (double i : new double[] {12, 15, 20, 40, 100}) {
            double expected = 1000.0 / (i * i - 100.0);
            double t = timeToTrip(new Fuse(10, 1000, 30), i, 1000.0);
            assertTrue(Math.abs(t - expected) <= DT + 1e-9, "I=" + i + ": " + t + " vs " + expected);
            assertTrue(t < prev); // mais corrente, disparo mais rapido
            prev = t;
        }
        assertEquals(1000.0 / 300.0, timeToTrip(new CircuitBreaker(10, 1000, 30, 8), 20.0, 100.0), DT + 1e-9);
    }

    @Test
    void aShortCircuitBlowsAFuseInTheFirstTick() {
        Fuse f = new Fuse(10, 1000, 30);
        assertTrue(f.update(1000.0, 0.05));
        assertTrue(f.isTripped());
        assertEquals(1.0, f.thermalFraction());
        assertFalse(f.update(1000.0, 0.05)); // nao dispara de novo
    }

    @Test
    void coolingGivesTheElementMemory() {
        // 2 s a 20 A (aquecimento 600 de 1000), depois 200 s a 5 A (resfria), depois sobrecarga de novo
        Fuse cooled = new Fuse(10, 1000, 30);
        for (int i = 0; i < 200; i++) assertFalse(cooled.update(20.0, DT));
        assertEquals(0.6, cooled.thermalFraction(), 1e-9);
        for (int i = 0; i < 20_000; i++) cooled.update(5.0, DT);
        assertTrue(cooled.thermalFraction() < 0.01);
        double afterCooling = timeToTrip(cooled, 20.0, 100.0);
        assertEquals(1000.0 / 300.0, afterCooling, 0.05); // quase "a frio" outra vez

        Fuse hot = new Fuse(10, 1000, 30);
        for (int i = 0; i < 200; i++) hot.update(20.0, DT);
        double immediately = timeToTrip(hot, 20.0, 100.0);
        assertEquals(1000.0 / 300.0 - 2.0, immediately, 0.05); // so falta o restante (1,33 s)
    }

    @Test
    void breakerHasAnInstantaneousMagneticTripAndCanBeReset() {
        CircuitBreaker b = new CircuitBreaker(10, 1000, 30, 8);
        assertEquals(80.0, b.magneticThresholdAmperes(), 1e-12);
        assertFalse(b.checkInstantaneous(79.9));
        assertTrue(b.update(80.0, 1.0e-9)); // instantaneo, sem depender de dt
        assertTrue(b.isTripped());
        assertFalse(b.update(5.0, 1.0));
        b.reset();
        assertFalse(b.isTripped());
        assertEquals(0.0, b.thermalFraction(), 1e-12);
        assertTrue(b.checkInstantaneous(-100.0)); // modulo da corrente
        // abaixo do limiar magnetico so atua pelo elemento termico
        CircuitBreaker slow = new CircuitBreaker(10, 1000, 30, 8);
        assertFalse(slow.update(79.0, 1.0e-6));
        assertTrue(slow.thermalFraction() < 0.01);
    }

    @Test
    void fusesAreSingleUseAndNeedReplacement() {
        Fuse f = new Fuse(10, 1000, 30);
        assertFalse(f.checkInstantaneous(1.0e6)); // so o elemento termico atua
        f.update(1000.0, 0.05);
        assertThrows(UnsupportedOperationException.class, f::reset);
        f.replace();
        assertFalse(f.isTripped());
        assertEquals(0.0, f.thermalFraction(), 1e-12);
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new Fuse(0, 1000, 30));
        assertThrows(IllegalArgumentException.class, () -> new Fuse(10, 0, 30));
        assertThrows(IllegalArgumentException.class, () -> new Fuse(10, 1000, 0));
        assertThrows(IllegalArgumentException.class, () -> new CircuitBreaker(10, 1000, 30, 1.0));
    }

    // ---------- rede protegida ----------

    private record Grid(ElectricalNetwork net, ProtectedGrid grid, int s, int j, int l, CableSpec c1, CableSpec c2) {}

    private static Grid grid(double loadOhms, ProtectiveDevice upstream, ProtectiveDevice downstream, double c1Max, double c2Max) {
        ElectricalNetwork net = new ElectricalNetwork(100);
        int s = net.addNode(ElectricalNodeSpec.source(new SourceModel(230.0, 0.05)));
        int j = net.addNode(ElectricalNodeSpec.junction());
        int l = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(loadOhms)));
        CableSpec c1 = new CableSpec(0.1, c1Max);
        CableSpec c2 = new CableSpec(0.1, c2Max);
        net.connect(s, j, c1);
        net.connect(j, l, c2);
        net.solve();
        ProtectedGrid g = new ProtectedGrid(net);
        if (upstream != null) g.protect(s, j, c1, upstream);
        if (downstream != null) g.protect(j, l, c2, downstream);
        return new Grid(net, g, s, j, l, c1, c2);
    }

    @Test
    void normalOperationNeverTrips() {
        Grid g = grid(8.0, new CircuitBreaker(32, 2000, 60, 8), null, 40, 40);
        for (int i = 0; i < 400; i++) {
            assertTrue(g.grid.tick(0.05).isEmpty());
        }
        assertEquals(230.0 / (0.05 + 0.1 + 0.1 + 8.0), g.net.cableState(g.s, g.j).currentAmperes(), 1e-9);
    }

    @Test
    void sustainedOverloadTripsThermallyBeforeTheCableIsHurtForLong() {
        CircuitBreaker b = new CircuitBreaker(32, 2000, 60, 8);
        Grid g = grid(5.0, b, null, 40, 40);
        double current = 230.0 / (0.05 + 0.1 + 0.1 + 5.0); // 43,8 A > 32 A nominais
        double expected = 2000.0 / (current * current - 32.0 * 32.0);
        double t = 0;
        List<TripEvent> events = List.of();
        while (events.isEmpty() && t < 30) {
            t += 0.05;
            events = g.grid.tick(0.05);
        }
        assertEquals(1, events.size());
        assertFalse(events.get(0).instantaneous());
        assertEquals(expected, t, 0.06);
        assertTrue(b.isTripped());
        assertEquals(ElectricalStatus.DEAD, g.net.state(g.l).status());
        assertEquals(0.0, g.net.state(g.l).voltageVolts());
        assertEquals(0.0, g.net.cableState(g.s, g.j).currentAmperes());
    }

    @Test
    void shortCircuitTripsInstantlyAndTheGridRecoversAfterReset() {
        CircuitBreaker b = new CircuitBreaker(32, 2000, 60, 8);
        Grid g = grid(8.0, b, null, 40, 40);
        g.grid.tick(0.05);
        g.net.setLoad(g.l, ElectricalLoad.resistive(0.001)); // curto controlado: 1 mohm
        List<TripEvent> events = g.grid.tick(0.05);
        assertEquals(1, events.size());
        assertTrue(events.get(0).instantaneous());
        assertTrue(Math.abs(events.get(0).currentAmperes()) > 800.0, "corrente de curto: " + events.get(0).currentAmperes());
        assertEquals(ElectricalStatus.DEAD, g.net.state(g.l).status());
        assertEquals(230.0, g.net.state(g.s).voltageVolts(), 1e-9); // fonte a vazio, protegida
        // limpar a falha, rearmar e voltar a energizar
        g.net.setLoad(g.l, ElectricalLoad.resistive(8.0));
        g.grid.reset(g.s, g.j);
        g.net.solve();
        assertEquals(ElectricalStatus.OK, g.net.state(g.l).status());
        assertTrue(g.net.state(g.l).voltageVolts() > 200.0);
        assertTrue(g.grid.tick(0.05).isEmpty());
    }

    @Test
    void downstreamBreakerIsolatesAModerateFaultWithoutTrippingUpstream() {
        CircuitBreaker up = new CircuitBreaker(63, 5000, 60, 8);    // magnetico 504 A
        CircuitBreaker down = new CircuitBreaker(16, 1000, 60, 8);  // magnetico 128 A
        Grid g = grid(1.0, up, down, 100, 32);                       // falha de 1 ohm: ~184 A
        List<TripEvent> events = g.grid.tick(0.05);
        assertEquals(1, events.size());
        assertEquals(g.l, events.get(0).nodeB());
        assertTrue(down.isTripped());
        assertFalse(up.isTripped());
        assertEquals(ElectricalStatus.DEAD, g.net.state(g.l).status());
        assertTrue(g.net.state(g.j).voltageVolts() > 200.0); // o trecho a montante continua energizado
    }

    @Test
    void aDeadShortTripsEveryBreakerThatSeesItAboveItsMagneticThreshold() {
        CircuitBreaker up = new CircuitBreaker(63, 5000, 60, 8);
        CircuitBreaker down = new CircuitBreaker(16, 1000, 60, 8);
        Grid g = grid(0.001, up, down, 100, 32);   // ~916 A, acima dos dois limiares: sem seletividade
        List<TripEvent> events = g.grid.tick(0.05);
        assertEquals(2, events.size());
        assertTrue(up.isTripped() && down.isTripped());
    }

    @Test
    void blownFusesStayOpenUntilReplaced() {
        Fuse f = new Fuse(32, 2000, 60);
        Grid g = grid(5.0, f, null, 40, 40);
        List<TripEvent> events = List.of();
        for (int i = 0; i < 2000 && events.isEmpty(); i++) events = g.grid.tick(0.05);
        assertEquals(1, events.size());
        for (int i = 0; i < 100; i++) assertTrue(g.grid.tick(0.05).isEmpty());
        assertEquals(ElectricalStatus.DEAD, g.net.state(g.l).status());
        assertThrows(UnsupportedOperationException.class, () -> g.grid.reset(g.s, g.j));
        g.net.setLoad(g.l, ElectricalLoad.resistive(8.0));
        g.grid.replaceFuse(g.s, g.j);
        g.net.solve();
        assertEquals(ElectricalStatus.OK, g.net.state(g.l).status());
        assertThrows(IllegalArgumentException.class, () -> g.grid.replaceFuse(g.j, g.l)); // sem protecao nesse cabo
    }

    @Test
    void protectionRulesAreEnforced() {
        ElectricalNetwork net = new ElectricalNetwork(10);
        int a = net.addNode(ElectricalNodeSpec.source(new SourceModel(12, 0.1)));
        int b = net.addNode(ElectricalNodeSpec.junction());
        CableSpec c = new CableSpec(0.1, 20.0);
        net.connect(a, b, c);
        net.solve();
        ProtectedGrid g = new ProtectedGrid(net);
        assertThrows(IllegalArgumentException.class, () -> g.protect(a, b, c, new Fuse(25, 1000, 30))); // nao protege o cabo
        g.protect(a, b, c, new Fuse(20, 1000, 30));
        assertThrows(IllegalArgumentException.class, () -> g.protect(b, a, c, new Fuse(10, 1000, 30))); // duplicada
        assertThrows(IllegalArgumentException.class, () -> g.protect(a, 99, c, new Fuse(10, 1000, 30)));
        assertThrows(IllegalArgumentException.class, () -> g.tick(0.0));
        assertNotNull(g.device(b, a));
    }
}
