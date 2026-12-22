package com.mechanica.electrical.transformer;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ClusterReport;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.electrical.ElectricalNodeSpec;
import com.mechanica.physics.electrical.SourceModel;
import java.util.List;
import org.junit.jupiter.api.Test;

class TransformerTest {
    private static final TransformerSpec STEP_UP = new TransformerSpec(10.0, 3000.0, 0.97, 0.005, 1.5);

    private static void near(double expected, double actual, double relTol, String ctx) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.max(Math.abs(expected), 1e-12), ctx + ": " + expected + " vs " + actual);
    }

    private static CableSpec cable(double ohms) {
        return new CableSpec(ohms, 10_000.0);
    }

    // ---------- modelo de perdas ----------

    @Test
    void lossModelHasCoreLossCopperLossAndTheRatedEfficiency() {
        assertEquals(3000.0 / 0.97, STEP_UP.inputPower(3000.0), 1e-9);
        assertEquals(0.97, STEP_UP.efficiencyAt(3000.0), 1e-12);
        assertEquals(15.0, STEP_UP.inputPower(0.0), 1e-12);       // perda no nucleo a vazio
        assertEquals(15.0, STEP_UP.coreLossWatts(), 1e-12);
        assertEquals(4500.0, STEP_UP.tripPowerWatts(), 1e-12);
        // eficiencia maxima em carga parcial (perdas no cobre ~ P²), baixa a vazio
        assertTrue(STEP_UP.efficiencyAt(600.0) > STEP_UP.efficiencyAt(3000.0));
        assertTrue(STEP_UP.efficiencyAt(600.0) > STEP_UP.efficiencyAt(20.0));
        // nunca ha mais saida do que entrada
        for (double out = 0; out <= 6000; out += 50) {
            assertTrue(STEP_UP.inputPower(out) >= out);
        }
        assertThrows(IllegalArgumentException.class, () -> new TransformerSpec(0, 100, 0.9, 0, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new TransformerSpec(2, 100, 1.0, 0, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new TransformerSpec(2, 100, 0.9, 0.5, 1.5)); // perda de nucleo > perda nominal
        assertThrows(IllegalArgumentException.class, () -> new TransformerSpec(2, 100, 0.9, 0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> STEP_UP.inputPower(-1.0));
    }

    // ---------- transformador acoplado a rede ----------

    private record Rig(ElectricalNetwork net, TransformerLink link, int gen, int p, int s, int load) {}

    private static Rig rig(TransformerSpec spec, double loadOhms) {
        ElectricalNetwork net = new ElectricalNetwork(100);
        int gen = net.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 0.1)));
        int p = net.addNode(ElectricalNodeSpec.junction());
        int s = net.addNode(ElectricalNodeSpec.junction());
        int load = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(loadOhms)));
        net.connect(gen, p, cable(0.5));
        net.connect(s, load, cable(2.0));
        TransformerLink link = new TransformerLink(net, p, s, spec);
        return new Rig(net, link, gen, p, s, load);
    }

    private static ElectricalCoupling.Result solve(Rig r) {
        return ElectricalCoupling.solve(r.net, List.of(r.link), 1e-6, 500);
    }

    @Test
    void stepUpRaisesTheVoltageAndConservesEnergy() {
        Rig r = rig(STEP_UP, 500.0);
        ElectricalCoupling.Result res = solve(r);
        assertTrue(res.converged(), "sweeps: " + res.sweeps() + " delta " + res.lastDeltaWatts());
        double vp = r.net.state(r.p).voltageVolts();
        near(10.0 * vp, r.net.state(r.s).voltageVolts(), 1e-5, "V_s = n V_p");
        assertTrue(r.net.state(r.s).voltageVolts() > 500.0);
        assertEquals(TransformerStatus.OK, r.link.status());
        // primario = perdas + secundario
        near(STEP_UP.inputPower(r.link.secondaryPowerWatts()), r.link.primaryPowerWatts(), 1e-7, "modelo de perdas");
        assertTrue(r.link.lossWatts() > 15.0);
        // a potencia no primario e a gerada menos a perda no cabo e na fonte
        ClusterReport a = r.net.report(r.gen);
        near(r.link.primaryPowerWatts(), a.servedWatts(), 1e-7, "carga do primario");
        // sistema: gerado = servido na carga real + perdas em cabos e fontes + perdas do transformador
        ClusterReport b = r.net.report(r.load);
        double consumption = b.servedWatts() - 0.0 + a.cableLossWatts() + a.sourceLossWatts() + b.cableLossWatts()
                + b.sourceLossWatts() + r.link.lossWatts();
        near(a.generatedWatts(), consumption, 1e-6, "balanco do sistema");
        // correntes: a tensao e ~10x e a corrente ~1/10 no secundario
        double is = Math.abs(r.net.cableState(r.s, r.load).currentAmperes());
        double ip = Math.abs(r.net.cableState(r.gen, r.p).currentAmperes());
        assertTrue(ip > 8.0 * is && ip < 12.0 * is, "Ip=" + ip + " Is=" + is);
    }

    @Test
    void noLoadDrawsOnlyTheCoreLossAndNoPrimaryVoltageMeansNoOutput() {
        Rig r = rig(STEP_UP, 500.0);
        r.net.setLoad(r.load, null);
        assertTrue(solve(r).converged());
        assertEquals(0.0, r.link.secondaryPowerWatts(), 1e-9);
        assertEquals(15.0, r.link.primaryPowerWatts(), 1e-6);
        assertEquals(TransformerStatus.OK, r.link.status());
        r.net.setSource(r.gen, null); // sem alimentacao
        solve(r);
        assertEquals(TransformerStatus.DEENERGIZED, r.link.status());
        assertEquals(0.0, r.link.primaryPowerWatts(), 1e-9);
        assertEquals(0.0, r.net.state(r.s).voltageVolts(), 1e-9);
    }

    @Test
    void overloadTripsTheTransformerAndItStaysOffUntilReset() {
        Rig r = rig(STEP_UP, 100.0); // ~7 kW pedidos, acima de 1,5 x 3 kW
        assertTrue(solve(r).converged());
        assertEquals(TransformerStatus.TRIPPED, r.link.status());
        assertEquals(0.0, r.link.secondaryPowerWatts());
        assertEquals(0.0, r.link.primaryPowerWatts());
        assertEquals(0.0, r.net.state(r.s).voltageVolts(), 1e-9);
        // continua desligado mesmo aliviando a carga ...
        r.net.setLoad(r.load, ElectricalLoad.resistive(500.0));
        solve(r);
        assertEquals(TransformerStatus.TRIPPED, r.link.status());
        // ... ate rearmar
        r.link.reset();
        assertTrue(solve(r).converged());
        assertEquals(TransformerStatus.OK, r.link.status());
        assertTrue(r.link.secondaryPowerWatts() > 0.0);
    }

    @Test
    void overloadBetweenRatedAndTripKeepsRunningWithAWarning() {
        // 2 kW nominais: carga de ~3,5 kW (acima de 2 kW, abaixo de 1,5 x = 3 kW? ajusta pelo disparo)
        TransformerSpec spec = new TransformerSpec(10.0, 1500.0, 0.97, 0.005, 3.0);
        Rig r = rig(spec, 300.0);
        assertTrue(solve(r).converged());
        assertTrue(r.link.secondaryPowerWatts() > 1500.0);
        assertEquals(TransformerStatus.OVERLOAD, r.link.status());
    }

    @Test
    void stepDownLowersTheVoltage() {
        TransformerSpec down = new TransformerSpec(0.1, 3000.0, 0.97, 0.005, 1.5);
        ElectricalNetwork net = new ElectricalNetwork(100);
        int gen = net.addNode(ElectricalNodeSpec.source(new SourceModel(1000.0, 0.1)));
        int p = net.addNode(ElectricalNodeSpec.junction());
        int s = net.addNode(ElectricalNodeSpec.junction());
        int load = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(5.0)));
        net.connect(gen, p, cable(1.0));
        net.connect(s, load, cable(0.05));
        TransformerLink link = new TransformerLink(net, p, s, down);
        assertTrue(ElectricalCoupling.solve(net, List.of(link), 1e-6, 500).converged());
        near(0.1 * net.state(p).voltageVolts(), net.state(s).voltageVolts(), 1e-5, "V_s = n V_p");
        assertTrue(net.state(s).voltageVolts() < 100.0);
        near(down.inputPower(link.secondaryPowerWatts()), link.primaryPowerWatts(), 1e-7, "perdas");
    }

    @Test
    void highVoltageTransmissionBeatsLowVoltageForTheSameLoad() {
        // direto: 100 V por uma linha de 1 ohm para 1000 W
        ElectricalNetwork direct = new ElectricalNetwork(10);
        int g0 = direct.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 1e-6)));
        int l0 = direct.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(1000.0)));
        direct.connect(g0, l0, cable(1.0));
        direct.solve();
        double directGeneration = direct.report(g0).generatedWatts();
        double directLoss = direct.report(g0).cableLossWatts();

        // com transformadores: sobe 10x, linha de 1 ohm a 1000 V, desce 10x
        TransformerSpec up = new TransformerSpec(10.0, 2000.0, 0.98, 0.005, 1.5);
        TransformerSpec down = new TransformerSpec(0.1, 2000.0, 0.98, 0.005, 1.5);
        ElectricalNetwork net = new ElectricalNetwork(20);
        int g = net.addNode(ElectricalNodeSpec.source(new SourceModel(100.0, 1e-6)));
        int p1 = net.addNode(ElectricalNodeSpec.junction());
        int s1 = net.addNode(ElectricalNodeSpec.junction());
        int p2 = net.addNode(ElectricalNodeSpec.junction());
        int s2 = net.addNode(ElectricalNodeSpec.junction());
        int load = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(1000.0)));
        net.connect(g, p1, cable(0.05));
        net.connect(s1, p2, cable(1.0));
        net.connect(s2, load, cable(0.05));
        TransformerLink t1 = new TransformerLink(net, p1, s1, up);
        TransformerLink t2 = new TransformerLink(net, p2, s2, down);
        ElectricalCoupling.Result res = ElectricalCoupling.solve(net, List.of(t1, t2), 1e-6, 2000);
        assertTrue(res.converged(), "sweeps " + res.sweeps() + " delta " + res.lastDeltaWatts());
        ClusterReport a = net.report(g);
        ClusterReport b = net.report(s1);
        ClusterReport c = net.report(load);
        assertEquals(1000.0, c.servedWatts(), 1e-6);
        assertTrue(c.demandWatts() == 1000.0 && c.status().name().equals("OK"));
        // a linha de alta tensao carrega ~1 A e perde ~1 W, contra ~127 W a 100 V
        assertTrue(Math.abs(net.cableState(s1, p2).currentAmperes()) < 1.2);
        assertTrue(b.cableLossWatts() < 2.0, "perda na linha de AT: " + b.cableLossWatts());
        assertTrue(directLoss > 100.0);
        // mesmo pagando as perdas dos dois transformadores, gasta-se menos energia na fonte
        assertTrue(a.generatedWatts() < directGeneration, a.generatedWatts() + " vs " + directGeneration);
        // balanco do sistema
        double consumption = c.servedWatts() + a.cableLossWatts() + a.sourceLossWatts() + b.cableLossWatts() + b.sourceLossWatts()
                + c.cableLossWatts() + c.sourceLossWatts() + t1.lossWatts() + t2.lossWatts();
        near(a.generatedWatts(), consumption, 1e-6, "balanco do sistema");
        // eficiencia total
        assertTrue(1000.0 / a.generatedWatts() > 1000.0 / directGeneration);
    }

    @Test
    void invalidLinks() {
        ElectricalNetwork net = new ElectricalNetwork(5);
        int a = net.addNode(ElectricalNodeSpec.junction());
        assertThrows(IllegalArgumentException.class, () -> new TransformerLink(net, a, a, STEP_UP));
        assertThrows(IllegalArgumentException.class, () -> new TransformerLink(null, a, a + 1, STEP_UP));
        assertThrows(IllegalArgumentException.class, () -> new TransformerLink(net, a, a + 1, null));
    }
}
