package com.mechanica.thermal;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.physics.math.Integrators;
import java.util.List;
import org.junit.jupiter.api.Test;

class ThermalTest {
    private static final ThermalSpec SPEC = new ThermalSpec(1000.0, 10.0); // tau = 100 s
    private static final double AMB = 300.0;
    private static final PhysicalProperties IRON = new PhysicalProperties(7870, 4.0, 350, 80, 1.0e7, 449, 800, 0.5);

    @Test
    void exactSolutionMatchesTheClosedForm() {
        assertEquals(350.0, ThermalMath.steadyTemperature(SPEC, AMB, 500.0), 1e-12);
        assertEquals(350.0 - 50.0 * Math.exp(-1.0), ThermalMath.temperatureAfter(SPEC, AMB, AMB, 500.0, 100.0), 1e-9);
        assertEquals(350.0, ThermalMath.temperatureAfter(SPEC, AMB, AMB, 500.0, 1.0e9), 1e-9);
        assertEquals(100.0, SPEC.timeConstantSeconds(), 1e-12);
        // isolado: linear
        ThermalSpec insulated = new ThermalSpec(1000.0, 0.0);
        assertEquals(350.0, ThermalMath.temperatureAfter(insulated, 300.0, AMB, 500.0, 100.0), 1e-12);
        assertEquals(Double.POSITIVE_INFINITY, ThermalMath.steadyTemperature(insulated, AMB, 500.0));
        assertEquals(Double.POSITIVE_INFINITY, insulated.timeConstantSeconds());
    }

    @Test
    void exactSolutionAgreesWithNumericIntegrationAndComposes() {
        double y = 280.0;
        for (int i = 0; i < 1000; i++) {
            y = Integrators.rk4((t, v) -> (500.0 - 10.0 * (v - AMB)) / 1000.0, i * 0.1, y, 0.1);
        }
        assertEquals(ThermalMath.temperatureAfter(SPEC, 280.0, AMB, 500.0, 100.0), y, 1e-9);
        double half = ThermalMath.temperatureAfter(SPEC, 280.0, AMB, 500.0, 40.0);
        assertEquals(ThermalMath.temperatureAfter(SPEC, 280.0, AMB, 500.0, 100.0),
                ThermalMath.temperatureAfter(SPEC, half, AMB, 500.0, 60.0), 1e-9);
    }

    @Test
    void energyBalanceHolds() {
        // C (T_fim - T_ini) = integral de (P - h (T - T_amb)) dt
        double dt = 0.01;
        double integral = 0.0;
        for (int i = 0; i < 20_000; i++) {
            double tMid = ThermalMath.temperatureAfter(SPEC, 280.0, AMB, 500.0, (i + 0.5) * dt);
            integral += (500.0 - 10.0 * (tMid - AMB)) * dt;
        }
        double delta = ThermalMath.temperatureAfter(SPEC, 280.0, AMB, 500.0, 200.0) - 280.0;
        assertEquals(1000.0 * delta, integral, 1e-2);
    }

    @Test
    void timeToReachIsTheInverseAndKnowsWhatIsUnreachable() {
        double t = ThermalMath.timeToReach(SPEC, AMB, AMB, 500.0, 340.0).orElseThrow();
        assertEquals(340.0, ThermalMath.temperatureAfter(SPEC, AMB, AMB, 500.0, t), 1e-9);
        assertEquals(-100.0 * Math.log(0.2), t, 1e-9);
        assertTrue(ThermalMath.timeToReach(SPEC, AMB, AMB, 500.0, 350.0).isEmpty()); // o proprio regime nunca e atingido
        assertTrue(ThermalMath.timeToReach(SPEC, AMB, AMB, 500.0, 360.0).isEmpty()); // alem do regime
        assertTrue(ThermalMath.timeToReach(SPEC, AMB, AMB, 500.0, 290.0).isEmpty()); // sentido contrario
        assertTrue(ThermalMath.timeToReach(SPEC, 320.0, AMB, 0.0, 320.0).isEmpty()); // ja esta la
        assertEquals(320.0, ThermalMath.temperatureAfter(SPEC, 400.0, AMB, 0.0,
                ThermalMath.timeToReach(SPEC, 400.0, AMB, 0.0, 320.0).orElseThrow()), 1e-9); // resfriando
        ThermalSpec insulated = new ThermalSpec(1000.0, 0.0);
        assertEquals(100.0, ThermalMath.timeToReach(insulated, 300.0, AMB, 500.0, 350.0).orElseThrow(), 1e-9);
        assertTrue(ThermalMath.timeToReach(insulated, 300.0, AMB, 0.0, 350.0).isEmpty());
    }

    @Test
    void equilibriumConservesEnergy() {
        double eq = ThermalMath.equilibriumTemperature(new double[] {1000.0, 3000.0}, new double[] {400.0, 300.0});
        assertEquals(325.0, eq, 1e-12);
        assertEquals(1000.0 * 400 + 3000.0 * 300, 4000.0 * eq, 1e-6);
        assertEquals(300.0, ThermalMath.equilibriumTemperature(new double[] {5.0}, new double[] {300.0}), 0.0);
        assertThrows(IllegalArgumentException.class, () -> ThermalMath.equilibriumTemperature(new double[0], new double[0]));
        assertThrows(IllegalArgumentException.class, () -> ThermalMath.equilibriumTemperature(new double[] {1}, new double[] {-1}));
    }

    @Test
    void heatCapacityComesFromTheMaterial() {
        ThermalSpec cube = ThermalSpec.of(IRON, 1.0, 5.0);
        assertEquals(7870.0 * 449.0, cube.heatCapacityJPerK(), 1e-6);
        ThermalSpec small = ThermalSpec.of(IRON, 0.001, 5.0);
        assertEquals(cube.heatCapacityJPerK() / 1000.0, small.heatCapacityJPerK(), 1e-6);
        assertThrows(IllegalArgumentException.class, () -> ThermalSpec.of(IRON, 0.0, 1.0));
        assertEquals(ThermalStatus.NORMAL, ThermalStatus.classify(400, 800));
        assertEquals(ThermalStatus.HOT, ThermalStatus.classify(640, 800));
        assertEquals(ThermalStatus.HOT, ThermalStatus.classify(800, 800));
        assertEquals(ThermalStatus.OVERHEATED, ThermalStatus.classify(801, 800));
    }

    // ---------- sistema orientado a eventos ----------

    @Test
    void readingNeedsNoUpdatesAndThresholdEventsFireAtTheExactTime() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 500.0);
        s.addThreshold(id, 340.0);
        long schedules = s.rescheduleCount();
        assertTrue(s.advanceTo(50.0).isEmpty());
        assertEquals(350.0 - 50.0 * Math.exp(-0.5), s.temperature(id), 1e-9);
        List<ThermalEvent> ev = s.advanceTo(1000.0);
        assertEquals(1, ev.size());
        assertEquals(-100.0 * Math.log(0.2), ev.get(0).timeSeconds(), 1e-9);
        assertTrue(ev.get(0).rising());
        assertEquals(340.0, ev.get(0).thresholdKelvin());
        assertTrue(s.advanceTo(2000.0).isEmpty()); // um cruzamento so
        assertEquals(schedules, s.rescheduleCount()); // nada mudou: nada recalculado
    }

    @Test
    void changingTheInputsReschedulesAndDiscardsStaleEvents() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 500.0);
        s.addThreshold(id, 340.0);
        s.advanceTo(50.0);
        s.setHeatPower(id, 0.0); // desliga antes de atingir: o evento de subida e cancelado
        assertTrue(s.advanceTo(5000.0).isEmpty());
        s.setHeatPower(id, 500.0);
        List<ThermalEvent> up = s.advanceTo(6000.0);
        assertEquals(1, up.size());
        s.setHeatPower(id, 0.0); // esfria e cruza de volta
        List<ThermalEvent> down = s.advanceTo(8000.0);
        assertEquals(1, down.size());
        assertFalse(down.get(0).rising());
        assertTrue(s.temperature(id) < 340.0);
    }

    @Test
    void ambientChangeRelaxesTowardTheNewAmbient() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 0.0);
        s.addThreshold(id, 280.0);
        s.advanceTo(10.0);
        s.setAmbient(id, 250.0);
        assertEquals(1, s.advanceTo(2000.0).size());
        assertEquals(250.0, s.temperature(id), 1e-3);
    }

    @Test
    void instantHeatJumpsTemperatureAndCrossesThresholds() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 0.0);
        s.addThreshold(id, 350.0);
        s.addHeat(id, 100_000.0); // +100 K
        assertEquals(400.0, s.temperature(id), 1e-9);
        List<ThermalEvent> ev = s.advanceTo(0.0);
        assertEquals(1, ev.size());
        assertTrue(ev.get(0).rising());
        // resfria e cruza de volta, uma unica vez
        List<ThermalEvent> back = s.advanceTo(10_000.0);
        assertEquals(1, back.size());
        assertFalse(back.get(0).rising());
        s.addHeat(id, -100.0);
        assertTrue(s.temperature(id) < 300.0);
        assertThrows(IllegalArgumentException.class, () -> s.addHeat(id, -1.0e9));
    }

    @Test
    void eventsComeInChronologicalOrder() {
        ThermalSystem s = new ThermalSystem();
        int slow = s.add(new ThermalSpec(4000.0, 10.0), AMB, AMB, 500.0);
        int fast = s.add(new ThermalSpec(500.0, 10.0), AMB, AMB, 500.0);
        s.addThreshold(slow, 340.0);
        s.addThreshold(fast, 340.0);
        s.addThreshold(fast, 320.0);
        List<ThermalEvent> ev = s.advanceTo(10_000.0);
        assertEquals(3, ev.size());
        assertEquals(fast, ev.get(0).bodyId());
        assertEquals(320.0, ev.get(0).thresholdKelvin());
        assertEquals(fast, ev.get(1).bodyId());
        assertEquals(slow, ev.get(2).bodyId());
        assertTrue(ev.get(0).timeSeconds() < ev.get(1).timeSeconds() && ev.get(1).timeSeconds() < ev.get(2).timeSeconds());
    }

    @Test
    void removedBodiesLoseTheirEventsAndIdleBodiesCostNothing() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 500.0);
        s.addThreshold(id, 340.0);
        s.remove(id);
        assertTrue(s.advanceTo(10_000.0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> s.temperature(id));
        for (int i = 0; i < 20_000; i++) {
            s.addThreshold(s.add(SPEC, AMB, AMB, 0.0), 400.0);
        }
        long schedules = s.rescheduleCount();
        long t0 = System.nanoTime();
        for (int tick = 1; tick <= 20_000; tick++) {
            assertTrue(s.advanceTo(10_000.0 + tick * 0.05).isEmpty());
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertEquals(schedules, s.rescheduleCount());
        assertTrue(ms < 500, "20 000 ticks com 20 000 corpos parados demoraram " + ms + " ms");
    }

    @Test
    void frequentChangesDoNotGrowTheEventQueueWithoutBound() {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, AMB, AMB, 500.0);
        s.addThreshold(id, 340.0);
        for (int i = 0; i < 100_000; i++) {
            s.setHeatPower(id, 500.0 + (i % 2)); // muda a cada chamada: gera um evento obsoleto por vez
        }
        assertTrue(s.pendingEventCount() <= 1024, "fila: " + s.pendingEventCount());
        List<ThermalEvent> ev = s.advanceTo(10_000.0);
        assertEquals(1, ev.size()); // o evento valido sobrevive a limpeza
    }

    @Test
    void snapshotsCoolWhileUnloadedAndAreValidated() throws Exception {
        ThermalSystem s = new ThermalSystem();
        int id = s.add(SPEC, 400.0, AMB, 0.0);
        ThermalSnapshot snap = s.snapshot(id);
        assertEquals(400.0, snap.temperatureKelvin(), 1e-12);
        s.remove(id);
        s.advanceTo(100.0); // descarregado por uma constante de tempo
        int back = s.restore(SPEC, snap, AMB);
        assertEquals(AMB + 100.0 * Math.exp(-1.0), s.temperature(back), 1e-9);
        // snapshot "do futuro" nao aquece nem esfria
        int future = s.restore(SPEC, new ThermalSnapshot(350.0, 1.0e9), AMB);
        assertEquals(350.0, s.temperature(future), 1e-12);
        assertEquals(350.0, ThermalSnapshot.fromStored(350.0, 5.0).temperatureKelvin());
        assertThrows(DataCorruptionException.class, () -> ThermalSnapshot.fromStored(0.0, 0.0));
        assertThrows(DataCorruptionException.class, () -> ThermalSnapshot.fromStored(Double.NaN, 0.0));
        assertThrows(DataCorruptionException.class, () -> ThermalSnapshot.fromStored(300.0, -1.0));
        assertThrows(DataCorruptionException.class, () -> ThermalSnapshot.fromStored(1.0e9, 0.0));
    }

    @Test
    void rejectsInvalidInputs() {
        ThermalSystem s = new ThermalSystem();
        assertThrows(IllegalArgumentException.class, () -> new ThermalSpec(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new ThermalSpec(1, -1));
        assertThrows(IllegalArgumentException.class, () -> s.add(SPEC, 0.0, AMB, 0.0));
        assertThrows(IllegalArgumentException.class, () -> s.add(SPEC, AMB, AMB, -1.0));
        int id = s.add(SPEC, AMB, AMB, 0.0);
        assertThrows(IllegalArgumentException.class, () -> s.setHeatPower(id, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> s.setAmbient(id, -5.0));
        s.advanceTo(10.0);
        assertThrows(IllegalArgumentException.class, () -> s.advanceTo(5.0));
    }
}
