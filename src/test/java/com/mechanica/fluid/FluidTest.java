package com.mechanica.fluid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.Constants;
import com.mechanica.thermal.transfer.SurfaceExchange;
import com.mechanica.thermal.transfer.ThermalNetwork;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class FluidTest {
    static final FluidProperties WATER = new FluidProperties(FluidPhase.LIQUID, 1000, 0, 1e-3, 4186, 273.15, 373.15);
    static final FluidProperties LAVA = new FluidProperties(FluidPhase.LIQUID, 2700, 0, 100, 1200, 1000, 2000);
    static final FluidProperties AIR = new FluidProperties(FluidPhase.GAS, 0, 0.02897, 1.8e-5, 1005, 80, 3000);
    private static final double ATM = Constants.STANDARD_ATMOSPHERE;
    private static final double G = Constants.STANDARD_GRAVITY;
    private static final double MAX = 2.0e6;
    private static final double ROUGH = 4.5e-5;

    private static FluidContents kg(double m) {
        return new FluidContents(m, 300);
    }

    private static PipeSpec pipe(double length, double diameter) {
        return PipeSpec.plain(length, diameter, ROUGH, MAX);
    }

    // ---------- atrito ----------

    @Test
    void frictionFactorCoversLaminarAndTurbulent() {
        assertEquals(0.064, FlowLaw.frictionFactor(1000, 1e-4), 1e-4);
        assertEquals(64.0 / 0.5, FlowLaw.frictionFactor(0.5, 1e-4), 1e-9);
        // Colebrook, resolvido por iteracao, em regime turbulento (Churchill e uma aproximacao explicita dele)
        for (double re : new double[] {1e4, 1e5, 1e6, 1e7}) {
            for (double rough : new double[] {1e-5, 1e-3, 1e-2}) {
                double x = 7;
                for (int i = 0; i < 100; i++) {
                    x = -2 * Math.log10(rough / 3.7 + 2.51 * x / re);
                }
                double colebrook = 1 / (x * x);
                assertEquals(colebrook, FlowLaw.frictionFactor(re, rough), 0.04 * colebrook, "Re=" + re + " e/D=" + rough);
            }
        }
    }

    @Test
    void laminarFlowMatchesHagenPoiseuille() {
        // lava: 100 Pa·s, tubo de 10 m e 0,5 m
        FlowLaw law = new FlowLaw(pipe(10, 0.5), LAVA, 1400, 1, 1);
        double dp = 50_000;
        double q = Math.PI * Math.pow(0.5, 4) * dp / (128 * 100 * 10);
        assertEquals(2700 * q, law.flow(dp), 1e-6 * 2700 * q);
        assertTrue(law.reynolds(law.flow(dp)) < 2000);
    }

    @Test
    void flowLawIsOddMonotonicAndItsSlopeIsTheDerivative() {
        FlowLaw law = new FlowLaw(pipe(20, 0.1), WATER, 300, 0.5, 1);
        double last = 0;
        for (double d = 1e-6; d < 1e7; d *= 1.7) {
            double f = law.flow(d);
            assertTrue(f > last);
            assertEquals(-f, law.flow(-d), 1e-12 * f);
            double numeric = (law.flow(d * 1.0001) - law.flow(d * 0.9999)) / (0.0002 * d);
            assertEquals(numeric, law.slope(d, f), 0.01 * numeric);
            last = f;
        }
        assertEquals(0.0, law.flow(0.0), 0.0);
    }

    // ---------- reservatorios ----------

    @Test
    void pressureGrowsWithDepthAndDensity() {
        FluidNetwork n = new FluidNetwork(10);
        TankSpec t = TankSpec.open(20, 2, MAX);
        int w = n.addTank(WATER, t, 0, kg(10_000));
        int l = n.addTank(LAVA, t, 0, new FluidContents(27_000, 1400));
        assertEquals(5.0, n.state(w).levelMeters(), 1e-12);
        assertEquals(0.5, n.state(w).fillFraction(), 1e-12);
        assertEquals(ATM + 1000 * G * 5, n.state(w).pressurePa(), 1e-6);
        assertEquals(ATM + 2700 * G * 5, n.state(l).pressurePa(), 1e-6);
        assertFalse(n.state(w).overpressure());
        assertTrue(n.state(l).temperatureInRange());
    }

    @Test
    void closedTankCompressesTheTrappedAir() {
        FluidNetwork n = new FluidNetwork(10);
        int c = n.addTank(WATER, TankSpec.closed(1, 1, MAX), 0, kg(500));
        assertEquals(2 * ATM + 1000 * G * 0.5, n.state(c).pressurePa(), 1e-6); // metade do volume, dobro da pressao
        double accepted = n.insert(c, 1000, 300);
        assertTrue(accepted < 500);
        assertEquals(MAX, n.state(c).pressurePa(), 1e-3); // para na pressao maxima
        assertEquals(0.0, n.insert(c, 10, 300), 1e-6);
        assertEquals(500 + accepted, n.extract(c, 1e9), 1e-9);
        assertEquals(0.0, n.state(c).massKg(), 0.0);
    }

    @Test
    void gasFollowsTheIdealGasLaw() {
        FluidNetwork n = new FluidNetwork(10);
        double r = AIR.specificGasConstant();
        assertEquals(287.0, r, 0.1);
        int g = n.addTank(AIR, TankSpec.closed(2, 1, MAX), 0, kg(5));
        double p = 5 * r * 300 / 2;
        assertEquals(p, n.state(g).pressurePa(), 1e-6);
        n.addHeat(g, 5 * 1005 * 300.0); // dobra a temperatura
        assertEquals(600, n.state(g).kelvin(), 1e-9);
        assertEquals(2 * p, n.state(g).pressurePa(), 1e-6);
    }

    // ---------- escoamento ----------

    @Test
    void connectedOpenTanksLevelOutAndSleep() {
        FluidNetwork n = new FluidNetwork(10);
        int a = n.addTank(WATER, TankSpec.open(10, 1, MAX), 0, kg(6000));
        int b = n.addTank(WATER, TankSpec.open(20, 3, MAX), 1, kg(0)); // base 1 m acima
        int p = n.connect(a, b, pipe(5, 0.1));
        n.advance(0.05);
        assertTrue(n.pipeState(p).massFlowKgPerS() > 0);
        for (int i = 0; i < 100 && n.activeClusterCount() > 0; i++) {
            n.advance(20);
        }
        assertEquals(0, n.activeClusterCount());
        assertEquals(6000, n.state(a).massKg() + n.state(b).massKg(), 1e-6);
        assertEquals(n.state(a).levelMeters(), 1 + n.state(b).levelMeters(), 1e-3); // mesma superficie livre
        assertEquals(2.25, n.state(a).levelMeters(), 1e-3);
        assertEquals(0.0, n.pipeState(p).massFlowKgPerS(), 0.0);
        long rebuilds = n.rebuildCount();
        n.advance(100);
        assertEquals(rebuilds, n.rebuildCount());
        n.insert(a, 1000, 300);
        assertEquals(1, n.activeClusterCount());
    }

    @Test
    void waterDoesNotClimbAboveItsLevel() {
        FluidNetwork n = new FluidNetwork(10);
        int low = n.addTank(WATER, TankSpec.open(10, 1, MAX), 0, kg(3000));
        int high = n.addTank(WATER, TankSpec.open(10, 1, MAX), 5, kg(0));
        n.connect(low, high, pipe(6, 0.1));
        for (int i = 0; i < 100; i++) {
            n.advance(1);
        }
        assertEquals(3000, n.state(low).massKg(), 1e-3);
        assertEquals(0.0, n.state(high).massKg(), 1e-3);
    }

    @Test
    void drainingFollowsTorricelliWithLosses() {
        // tubo curto com perda localizada K = 1 e saida livre: v = sqrt(2 g h / (1 + fL/D)), esvazia em tempo finito
        FluidNetwork n = new FluidNetwork(10);
        int t = n.addTank(WATER, TankSpec.open(4, 1, MAX), 0, kg(4000));
        int out = n.addBoundary(WATER, 0, ATM, 300);
        int p = n.connect(t, out, new PipeSpec(0.01, 0.1, 0, 1, MAX, false, null));
        double area = Math.PI * 0.01 / 4;
        double total = Math.sqrt(2 * 4 / G) / area; // ideal, sem fL/D
        n.advance(0.01);
        assertEquals(Math.sqrt(2 * G * 4), n.pipeState(p).velocityMPerS(), 0.02);
        for (int i = 0; i < 400; i++) {
            n.advance(total / 800);
        }
        assertEquals(1000, n.state(t).massKg(), 15); // na metade do tempo resta 1/4 do volume
        n.advance(total);
        assertEquals(0.0, n.state(t).massKg(), 1e-6);
        assertEquals(-4000, n.boundaryMassKg(), 1e-6);
        assertEquals(0, n.unconvergedSteps());
    }

    @Test
    void parallelAndSeriesPipesShareTheFlow() {
        FluidNetwork n = new FluidNetwork(10);
        int lake = n.addBoundary(WATER, 10, ATM, 300);
        int mid = n.addJunction(WATER, 0, MAX, 300);
        int out = n.addBoundary(WATER, 0, ATM, 300);
        int feed = n.connect(lake, mid, pipe(10, 0.2));
        int thin = n.connect(mid, out, pipe(10, 0.05));
        int thick = n.connect(mid, out, pipe(10, 0.1));
        n.advance(1);
        double in = n.pipeState(feed).massFlowKgPerS();
        assertEquals(in, n.pipeState(thin).massFlowKgPerS() + n.pipeState(thick).massFlowKgPerS(), 1e-6 * in);
        assertTrue(n.pipeState(thick).massFlowKgPerS() > 4 * n.pipeState(thin).massFlowKgPerS());
        assertTrue(n.state(mid).pressurePa() > ATM && n.state(mid).pressurePa() < ATM + 10 * 1000 * G);
        n.setOpening(thick, 0.3);
        n.advance(1);
        assertTrue(n.pipeState(feed).massFlowKgPerS() < in);
        n.setOpening(thick, 0);
        n.advance(1);
        assertEquals(0.0, n.pipeState(thick).massFlowKgPerS(), 0.0);
        assertEquals(n.pipeState(feed).massFlowKgPerS(), n.pipeState(thin).massFlowKgPerS(), 1e-6);
    }

    @Test
    void pumpLiftsWaterWithinItsCurveAndNeedsPower() {
        FluidNetwork n = new FluidNetwork(10);
        int lake = n.addBoundary(WATER, 0, ATM, 300);
        int tank = n.addTank(WATER, TankSpec.open(5, 1, MAX), 10, kg(0));
        PumpSpec pump = new PumpSpec(150_000, 0.02, 0.7); // ~15 m de coluna
        int p = n.connect(lake, tank, pipe(12, 0.1).withPump(pump).withCheckValve());
        n.advance(1);
        PipeState s = n.pipeState(p);
        assertTrue(s.massFlowKgPerS() > 0);
        double q = s.volumeFlowM3PerS();
        double gain = 150_000 * (1 - q * q / (0.02 * 0.02));
        assertEquals(gain * q / 0.7, s.pumpWatts(), 1e-6 * s.pumpWatts());
        assertTrue(s.pumpWatts() * 0.7 > q * 1000 * G * 10); // paga o desnivel e o atrito
        n.setPumpSpeed(p, 0.5); // um quarto da pressao: ~3,8 m, nao alcanca
        n.advance(5);
        double held = n.state(tank).massKg();
        n.advance(60);
        assertEquals(held, n.state(tank).massKg(), 1e-6); // e a retencao impede a volta
        assertEquals(0.0, n.pipeState(p).pumpWatts(), 0.0);
        n.setPumpSpeed(p, 1);
        for (int i = 0; i < 40; i++) {
            n.advance(60);
        }
        assertEquals(5000, n.state(tank).massKg(), 1); // enche e para
        assertEquals(0, n.unconvergedSteps()); // cheio, com a retencao fechando: caso que ja falhou
    }

    @Test
    void emptyTankCannotFeedAPump() {
        FluidNetwork n = new FluidNetwork(10);
        int low = n.addTank(WATER, TankSpec.open(1, 1, MAX), 0, kg(100));
        int high = n.addTank(WATER, TankSpec.open(1, 1, MAX), 3, kg(0));
        int p = n.connect(low, high, pipe(4, 0.05).withPump(new PumpSpec(200_000, 0.01, 0.6)).withCheckValve());
        for (int i = 0; i < 60; i++) {
            n.advance(1);
        }
        assertEquals(0.0, n.state(low).massKg(), 1e-6);
        assertEquals(100.0, n.state(high).massKg(), 1e-6);
        assertEquals(0.0, n.pipeState(p).massFlowKgPerS(), 1e-6);
    }

    @Test
    void viscousFluidIsMuchSlower() {
        double[] flow = new double[2];
        var fluids = List.of(WATER, LAVA);
        for (int i = 0; i < 2; i++) {
            FluidNetwork n = new FluidNetwork(10);
            int a = n.addTank(fluids.get(i), TankSpec.open(5, 1, MAX), 0, new FluidContents(fluids.get(i).density() * 4, 1200));
            int b = n.addTank(fluids.get(i), TankSpec.open(5, 1, MAX), 0, new FluidContents(0, 1200));
            int p = n.connect(a, b, pipe(10, 0.1));
            n.advance(0.05);
            flow[i] = n.pipeState(p).volumeFlowM3PerS();
        }
        assertTrue(flow[0] > 100 * flow[1]);
    }

    @Test
    void gasEqualizesPressure() {
        FluidNetwork n = new FluidNetwork(10);
        int a = n.addTank(AIR, TankSpec.closed(1, 1, MAX), 0, kg(10));
        int b = n.addTank(AIR, TankSpec.closed(3, 1, MAX), 50, kg(0));
        int p = n.connect(a, b, pipe(10, 0.05));
        n.advance(0.05);
        assertTrue(n.pipeState(p).massFlowKgPerS() > 0);
        double last = n.state(a).pressurePa();
        for (int i = 0; i < 500 && n.activeClusterCount() > 0; i++) {
            n.advance(1);
            assertTrue(n.state(a).pressurePa() <= last + 1e-6);
            last = n.state(a).pressurePa();
        }
        assertEquals(10, n.state(a).massKg() + n.state(b).massKg(), 1e-9);
        assertEquals(n.state(a).pressurePa(), n.state(b).pressurePa(), 1e-3 * n.state(a).pressurePa());
        assertEquals(2.5, n.state(a).massKg(), 0.01);
    }

    @Test
    void overpressureIsReported() {
        FluidNetwork n = new FluidNetwork(10);
        int lake = n.addBoundary(WATER, 100, ATM, 300); // ~1 MPa de coluna
        int weak = n.addJunction(WATER, 0, 500_000, 300);
        int p = n.connect(lake, weak, PipeSpec.plain(100, 0.1, ROUGH, 600_000));
        n.advance(1);
        assertTrue(n.state(weak).overpressure());
        assertTrue(n.pipeState(p).overpressure());
    }

    // ---------- temperatura ----------

    @Test
    void flowCarriesHeatAndMixes() {
        FluidNetwork n = new FluidNetwork(10);
        int hot = n.addTank(WATER, TankSpec.open(4, 1, MAX), 5, new FluidContents(1000, 360));
        int cold = n.addTank(WATER, TankSpec.open(4, 1, MAX), 0, new FluidContents(1000, 280));
        n.connect(hot, cold, pipe(6, 0.1).withCheckValve());
        for (int i = 0; i < 300; i++) {
            n.advance(1);
        }
        assertEquals(2000, n.state(cold).massKg(), 1e-6);
        assertEquals(320, n.state(cold).kelvin(), 1e-6);
        assertEquals(0, n.unconvergedSteps());
    }

    @Test
    void heatExchangerWarmsTheWaterAndConservesEnergy() {
        FluidNetwork n = new FluidNetwork(10);
        ThermalNetwork h = new ThermalNetwork(10);
        int water = n.addTank(WATER, TankSpec.open(1, 1, MAX), 0, kg(100));
        int plate = h.addBody(50_000, SurfaceExchange.ADIABATIC, 600, 300, 0);
        double start = 50_000 * 600.0 + 100 * 4186 * 300.0;
        double total = 0;
        for (int i = 0; i < 2000; i++) {
            double q = FluidHeatExchange.exchange(h, plate, n, water, 500, 1);
            assertTrue(q >= 0);
            total += q;
            h.advance(1);
            n.advance(1);
        }
        assertEquals(50_000 * (600 - h.temperature(plate)), total, 1e-3);
        assertEquals(start, 50_000 * h.temperature(plate) + 100 * 4186 * n.state(water).kelvin(), 1e-3);
        assertEquals(h.temperature(plate), n.state(water).kelvin(), 1e-3);
        n.extract(water, 1000);
        assertEquals(0.0, FluidHeatExchange.exchange(h, plate, n, water, 500, 1), 0.0);
    }

    // ---------- robustez ----------

    @Test
    void randomNetworksConserveMassAndEnergyAndStayInRange() {
        Random r = new Random(24);
        for (int trial = 0; trial < 300; trial++) {
            boolean gas = trial % 3 == 0;
            FluidProperties f = gas ? AIR : WATER;
            FluidNetwork n = new FluidNetwork(100);
            int count = 2 + r.nextInt(12);
            int[] id = new int[count];
            for (int i = 0; i < count; i++) {
                double z = gas ? 0 : 10 * r.nextDouble();
                TankSpec t = r.nextInt(4) == 0 ? TankSpec.junction(1e8)
                        : new TankSpec(0.5 + 5 * r.nextDouble(), 0.5 + r.nextDouble(), r.nextBoolean(), 1e8);
                double fill = r.nextInt(3) == 0 ? 0 : 0.8 * r.nextDouble();
                double mass = fill * t.volumeM3() * (gas ? 10 : 1000);
                id[i] = n.addTank(f, t, z, new FluidContents(mass, 280 + 80 * r.nextDouble()));
                if (i > 0) {
                    connectRandom(n, id[r.nextInt(i)], id[i], gas, r);
                }
            }
            for (int k = 0; k < count / 2; k++) {
                int a = r.nextInt(count);
                int b = r.nextInt(count);
                if (a != b) {
                    connectRandom(n, id[a], id[b], gas, r);
                }
            }
            if (r.nextBoolean()) {
                n.connect(n.addBoundary(f, 3, 2 * ATM, 350), id[0], pipe(5, 0.1));
            }
            double[] before = totals(n, id, f);
            for (int s = 0; s < 60; s++) {
                n.advance(0.05 + 3 * r.nextDouble());
                for (int i : id) {
                    TankState st = n.state(i);
                    assertTrue(st.massKg() >= 0 && st.fillFraction() <= 1 + 1e-9);
                    assertTrue(st.kelvin() >= 280 - 1e-6 && st.kelvin() <= 360 + 1e-6, "" + st.kelvin());
                    assertTrue(Double.isFinite(st.pressurePa()));
                }
            }
            assertEquals(0, n.unconvergedSteps(), "rede " + trial);
            double[] after = totals(n, id, f);
            double scale = Math.max(1, before[0] + Math.abs(n.boundaryMassKg()));
            assertEquals(before[0] + n.boundaryMassKg(), after[0], 1e-7 * scale, "massa " + trial);
            assertEquals(before[1] + n.boundaryEnergyJoules(), after[1], 1e-7 * scale * f.specificHeat() * 300, "energia " + trial);
        }
    }

    private static void connectRandom(FluidNetwork n, int a, int b, boolean gas, Random r) {
        PipeSpec p = new PipeSpec(1 + 20 * r.nextDouble(), 0.03 + 0.2 * r.nextDouble(), ROUGH, r.nextInt(3), 1e8, false, null);
        if (!gas && r.nextInt(3) == 0) {
            p = p.withPump(new PumpSpec(2e5 * r.nextDouble() + 1, 0.01 + 0.05 * r.nextDouble(), 0.7));
        }
        if (r.nextInt(3) == 0) {
            p = p.withCheckValve();
        }
        int id = n.connect(a, b, p);
        n.setOpening(id, r.nextInt(5) / 4.0);
    }

    private static double[] totals(FluidNetwork n, int[] ids, FluidProperties f) {
        double m = 0;
        double e = 0;
        for (int i : ids) {
            m += n.state(i).massKg();
            e += n.state(i).massKg() * f.specificHeat() * n.state(i).kelvin();
        }
        return new double[] {m, e};
    }

    @Test
    void removingNodesAndPipesSplitsTheNetwork() {
        FluidNetwork n = new FluidNetwork(10);
        int a = n.addTank(WATER, TankSpec.open(5, 1, MAX), 0, kg(4000));
        int b = n.addTank(WATER, TankSpec.open(5, 1, MAX), 0, kg(0));
        int c = n.addTank(WATER, TankSpec.open(5, 1, MAX), 0, kg(0));
        n.connect(a, b, pipe(2, 0.1));
        int bc = n.connect(b, c, pipe(2, 0.1));
        n.advance(5);
        n.removeNode(b);
        double left = n.state(a).massKg();
        n.advance(10);
        assertEquals(left, n.state(a).massKg(), 0.0);
        assertEquals(0, n.activeClusterCount());
        assertThrows(IllegalArgumentException.class, () -> n.pipeState(bc));
        assertThrows(IllegalArgumentException.class, () -> n.state(b));
    }

    @Test
    void contentsSurviveSavingAndRejectCorruption() throws Exception {
        assertEquals(new FluidContents(5, 300), FluidContents.fromStored(5, 300));
        assertThrows(DataCorruptionException.class, () -> FluidContents.fromStored(-1, 300));
        assertThrows(DataCorruptionException.class, () -> FluidContents.fromStored(1, 0));
        assertThrows(DataCorruptionException.class, () -> FluidContents.fromStored(Double.NaN, 300));
        // um tanque cheio salvo volta igual
        FluidNetwork n = new FluidNetwork(10);
        int a = n.addTank(WATER, TankSpec.closed(1, 1, MAX), 0, kg(0));
        n.insert(a, 1e6, 310);
        int b = n.addTank(WATER, TankSpec.closed(1, 1, MAX), 0, n.contents(a));
        assertEquals(n.state(a), n.state(b));
    }

    @Test
    void rejectsInvalidInputs() {
        FluidNetwork n = new FluidNetwork(4);
        int a = n.addTank(WATER, TankSpec.open(1, 1, MAX), 0, kg(0));
        int l = n.addTank(LAVA, TankSpec.open(1, 1, MAX), 0, kg(0));
        int x = n.addBoundary(WATER, 0, ATM, 300);
        int y = n.addBoundary(WATER, 0, ATM, 300);
        assertThrows(IllegalStateException.class, () -> n.addBoundary(WATER, 0, ATM, 300));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, l, pipe(1, 0.1))); // fluidos diferentes
        assertThrows(IllegalArgumentException.class, () -> n.connect(x, y, pipe(1, 0.1)));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, a, pipe(1, 0.1)));
        assertThrows(IllegalArgumentException.class, () -> n.insert(x, 1, 300));
        assertThrows(IllegalArgumentException.class, () -> n.addHeat(a, 10)); // vazio
        int p = n.connect(a, x, pipe(1, 0.1));
        assertThrows(IllegalArgumentException.class, () -> n.setPumpSpeed(p, 1));
        assertThrows(IllegalArgumentException.class, () -> n.setOpening(p, 1.5));
        assertThrows(IllegalArgumentException.class, () -> pipe(0, 0.1));
        assertThrows(IllegalArgumentException.class, () -> TankSpec.open(1, 1, 50_000));
        assertThrows(IllegalArgumentException.class, () -> new FluidProperties(FluidPhase.GAS, 1, 0, 1, 1, 1, 2));
        FluidNetwork g = new FluidNetwork(4);
        int g1 = g.addTank(AIR, TankSpec.closed(1, 1, MAX), 0, kg(1));
        int g2 = g.addTank(AIR, TankSpec.closed(1, 1, MAX), 0, kg(1));
        assertThrows(IllegalArgumentException.class, () -> g.connect(g1, g2, pipe(1, 0.1).withPump(new PumpSpec(1, 1, 1))));
        assertThrows(IllegalArgumentException.class, () -> g.addTank(AIR, TankSpec.closed(1, 1, MAX), 0, kg(1000)));
    }

    // ---------- dados ----------

    @Test
    void bundledFluidsAreValid() throws Exception {
        for (String name : List.of("water", "lava", "air")) {
            String json;
            try (InputStream in = FluidTest.class.getResourceAsStream("/data/mechanica/mechanica/fluid/" + name + ".json")) {
                assertNotNull(in, "JSON ausente: " + name);
                json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            Matcher phase = Pattern.compile("\"phase\"\\s*:\\s*\"(\\w+)\"").matcher(json);
            assertTrue(phase.find());
            FluidDefinition d = new FluidDefinition(phase.group(1), "fluid.mechanica." + name, List.of(), number(json, "density"),
                    number(json, "molar_mass"), number(json, "viscosity"), number(json, "specific_heat"),
                    number(json, "min_temperature"), number(json, "max_temperature"));
            assertTrue(d.validate().isEmpty(), name + ": " + d.validate());
            assertEquals(name.equals("water") ? WATER : name.equals("lava") ? LAVA : AIR, d.properties());
        }
        FluidDefinition bad = new FluidDefinition("plasma", "", List.of("x", "a:b", "a:b"), 1, 0, 1, 1, 1, 2);
        assertEquals(4, bad.validate().size());
        assertEquals(1, new FluidDefinition("liquid", "k", List.of(), 0, 0, 1, 1, 1, 2).validate().size());
    }

    private static double number(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : 0.0;
    }
}
