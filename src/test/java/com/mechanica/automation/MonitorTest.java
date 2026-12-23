package com.mechanica.automation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.machine.MachineTotals;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.monitor.*;
import com.mechanica.industrial.engine.*;
import com.mechanica.industrial.machine.*;
import com.mechanica.mechanical.ClusterStatus;
import com.mechanica.mechanical.NodeState;
import com.mechanica.thermal.combustion.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MonitorTest {
    @Test
    void historyKeepsTheNewestInOrder() {
        History h = new History(4);
        assertEquals(0, h.series(Quantity.POWER).length);
        for (int i = 1; i <= 6; i++) {
            h.add(i == 5 ? Map.of() : Map.of(Quantity.POWER, (double) i));
        }
        assertEquals(Arrays.toString(new float[] {3, 4, Float.NaN, 6}), Arrays.toString(h.series(Quantity.POWER)));
        h.add(Map.of(Quantity.TORQUE, 9.0)); // grandeza que so apareceu agora
        assertEquals(Arrays.toString(new float[] {Float.NaN, Float.NaN, Float.NaN, 9}), Arrays.toString(h.series(Quantity.TORQUE)));
        assertEquals(4, h.series(Quantity.VOLTAGE).length);
    }

    @Test
    void rateUsesTheWindowAndNoticesAReplacedMachine() {
        RateMeter r = new RateMeter(10, 1);
        r.add(100);
        assertTrue(Double.isNaN(r.perMinute()));
        for (int i = 1; i <= 30; i++) {
            r.add(100 + 2 * i);
        }
        assertEquals(120, r.perMinute(), 1e-9);
        for (int i = 0; i < 10; i++) {
            r.add(160);
        }
        assertEquals(0, r.perMinute(), 1e-9);
        r.add(3);
        assertTrue(Double.isNaN(r.perMinute()));
    }

    @Test
    void eventsMergeWhenTheProblemFlickers() {
        EventLog log = new EventLog();
        assertFalse(log.observe(MachineState.OPERATING, 0));
        assertTrue(log.observe(MachineState.OVERLOADED, 10));
        assertFalse(log.observe(MachineState.OVERLOADED, 20)); // o mesmo, sem sair
        log.observe(MachineState.OPERATING, 30);
        assertTrue(log.observe(MachineState.OVERLOADED, 40));
        assertEquals(List.of(new EventLog.Event(MachineState.OVERLOADED, 40, 2)), log.events());
        log.observe(MachineState.IDLE, 50);
        log.observe(MachineState.OVERLOADED, 5000);
        assertEquals(2, log.events().size());
        for (int i = 0; i < 40; i++) {
            log.observe(i % 2 == 0 ? MachineState.DAMAGED : MachineState.BLOCKED, 6000 + i);
        }
        assertEquals(EventLog.CAPACITY, log.events().size());
        EventLog copy = new EventLog();
        copy.restore(log.events());
        assertEquals(log.events(), copy.events());
        assertThrows(IllegalArgumentException.class, () -> new EventLog.Event(MachineState.DAMAGED, 1, 0));
    }

    @Test
    void chartScaleAlwaysCoversTheData() {
        assertEquals(new ChartScale(0, 1), ChartScale.of(new float[] {Float.NaN}));
        assertEquals(new ChartScale(0, 1), ChartScale.of(new float[] {0, 0}));
        Random r = new Random(45);
        for (int i = 0; i < 20_000; i++) {
            float base = (float) (Math.pow(10, r.nextDouble() * 12 - 3) * (r.nextInt(4) == 0 ? -1 : 1));
            float[] s = {base, (float) (base * (1 + r.nextDouble())), Float.NaN, base * 1.0001f};
            ChartScale c = ChartScale.of(s);
            assertTrue(c.max() > c.min());
            for (float v : s) {
                if (!Float.isNaN(v)) {
                    double tolerance = 1e-9 * Math.abs(v);
                    assertTrue(v >= c.min() - tolerance && v <= c.max() + tolerance, v + " fora de " + c);
                    assertTrue(c.fraction(v) >= 0 && c.fraction(v) <= 1);
                }
            }
            assertTrue(base < 0 || c.min() >= 0);
        }
    }

    @Test
    void machineCountsEnergyAndJobs() {
        MachineSpec spec = MachineSpec.builder(1000).build();
        Machine m = new Machine(spec, MachineStatus.fresh(293));
        MachineWork endless = new MachineWork() {
            @Override
            public Optional<Job> next() {
                return Optional.of(new Job("x", 100, 1, 0));
            }

            @Override
            public boolean hasRoom(Job j) {
                return true;
            }

            @Override
            public void complete(Job j) {}
        };
        for (int i = 0; i < 200; i++) {
            m.tick(MachineEnvironment.simple(293, 1), endless, 100, 0.05); // recebe o dobro do que consegue usar
        }
        assertEquals(20_000, m.totals().receivedJoules(), 1e-6);
        assertEquals(10_000, m.totals().usefulJoules(), 1e-6);
        assertEquals(100, m.totals().jobs());
        assertEquals(0.5, m.totals().efficiency(), 1e-9);
        assertEquals(m.totals(), new Machine(spec, m.status()).totals()); // sobrevive a salvar e a mudar de tamanho
        assertTrue(Double.isNaN(MachineTotals.ZERO.efficiency()));
        assertThrows(IllegalArgumentException.class, () -> new MachineTotals(Double.NaN, 0, 0));
    }

    @Test
    void engineEfficiencyComesFromFuelAndShaft() {
        FuelEngine e = new FuelEngine(new Machine(FuelEngineSpecs.MACHINE, MachineStatus.fresh(293)), EngineSpec.STANDARD, FireboxState.EMPTY);
        FuelSupply coal = new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                return Optional.of(new FuelSpec(FuelKind.COAL, 4e6));
            }

            @Override
            public void take() {}
        };
        double fuel = 0;
        for (int i = 0; i < 1000; i++) {
            fuel += e.tick(MachineEnvironment.simple(293, 1), coal, new NodeState(15, 600, 9000, ClusterStatus.NORMAL, 0), 0.05).fuelJoules();
        }
        assertEquals(fuel, e.machine().totals().receivedJoules(), 1e-3);
        assertEquals(450_000, e.machine().totals().usefulJoules(), 1e-3);
        assertEquals(EngineSpec.STANDARD.torque().efficiency(), e.machine().totals().efficiency(), 1e-6);
    }
}
