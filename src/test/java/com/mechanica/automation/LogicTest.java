package com.mechanica.automation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.logic.LogicFunction;
import com.mechanica.automation.logic.LogicModule;
import com.mechanica.automation.sensor.SensorSettings;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.structures.selection.GridPos;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LogicTest {
    private static int hold(LogicModule m, int a, int b, int ticks) {
        int out = 0;
        for (int i = 0; i < ticks; i++) {
            out = m.tick(a, b);
        }
        return out;
    }

    /** Ajusta para o tempo de meio segundo (10 ticks). */
    private static LogicModule fast(LogicFunction f) {
        LogicModule m = LogicModule.of(f).adjusted(-7);
        assertEquals(0.5, m.seconds(), 0.0);
        return m;
    }

    @Test
    void conditions() {
        int[][] table = {{0, 0, 0, 0, 0}, {3, 0, 0, 15, 15}, {0, 9, 0, 15, 15}, {1, 1, 15, 15, 0}};
        for (int[] r : table) {
            assertEquals(r[2], LogicModule.of(LogicFunction.ALL).tick(r[0], r[1]));
            assertEquals(r[3], LogicModule.of(LogicFunction.ANY).tick(r[0], r[1]));
            assertEquals(r[4], LogicModule.of(LogicFunction.DIFFERENT).tick(r[0], r[1]));
        }
    }

    @Test
    void comparisonsUseTheSideSignalWhenThereIsOne() {
        LogicModule above = LogicModule.of(LogicFunction.ABOVE);
        LogicModule below = LogicModule.of(LogicFunction.BELOW);
        LogicModule limit = LogicModule.of(LogicFunction.LIMIT);
        for (int a = 0; a <= 15; a++) {
            assertEquals(a >= 8 ? 15 : 0, above.tick(a, 0));
            assertEquals(a >= 3 ? 15 : 0, above.tick(a, 3));
            assertEquals(a < 8 ? 15 : 0, below.tick(a, 0));
            assertEquals(Math.min(a, 8), limit.tick(a, 0));
            assertEquals(Math.min(a, 12), limit.tick(a, 12));
        }
    }

    @Test
    void onDelayNeedsTheWholeTime() {
        LogicModule m = fast(LogicFunction.ON_DELAY);
        assertEquals(0, hold(m, 1, 0, 10));
        assertEquals(15, m.tick(1, 0));
        assertEquals(0, m.tick(0, 0));
        assertEquals(0, hold(m, 1, 0, 9));
        m.tick(0, 0); // interrompido: recomeca
        assertEquals(0, hold(m, 1, 0, 10));
        assertEquals(15, m.tick(1, 0));
        assertEquals(0, m.tick(1, 1));
    }

    @Test
    void offDelayAndPulseLastExactlyTheTime() {
        LogicModule off = fast(LogicFunction.OFF_DELAY);
        assertEquals(0, off.tick(0, 0));
        assertEquals(15, hold(off, 5, 0, 100));
        assertEquals(15, hold(off, 0, 0, 9));
        assertEquals(0, off.tick(0, 0));
        LogicModule pulse = fast(LogicFunction.PULSE);
        assertEquals(15, hold(pulse, 1, 0, 10)); // mesmo com A presa, dura so o tempo
        assertEquals(0, hold(pulse, 1, 0, 50));
        pulse.tick(0, 0);
        assertEquals(15, pulse.tick(1, 0));
        assertEquals(15, hold(pulse, 0, 0, 9));
        assertEquals(0, pulse.tick(0, 0));
    }

    @Test
    void latchPrefersToStop() {
        LogicModule m = LogicModule.of(LogicFunction.LATCH);
        assertEquals(0, m.tick(0, 0));
        m.tick(1, 0);
        assertEquals(15, m.tick(0, 0));
        assertEquals(0, m.tick(1, 1));
        assertEquals(0, m.tick(0, 0));
    }

    @Test
    void sequenceStepsOncePerPress() {
        LogicModule m = LogicModule.of(LogicFunction.SEQUENCE).adjusted(-5); // 3 passos
        for (int expected : new int[] {1, 2, 3, 0, 1}) {
            assertEquals(expected, hold(m, 15, 0, 7));
            assertEquals(expected, hold(m, 0, 0, 3));
        }
        assertEquals(0, m.tick(0, 4));
    }

    @Test
    void interlockNeedsANewRequestAfterTripping() {
        LogicModule m = LogicModule.of(LogicFunction.INTERLOCK);
        assertEquals(7, m.tick(7, 1));
        assertEquals(0, m.tick(7, 0));
        assertEquals(0, hold(m, 7, 15, 100)); // a permissao voltou, mas nao religa sozinho
        assertEquals(0, m.tick(0, 15));
        assertEquals(7, m.tick(7, 15));
    }

    @Test
    void savedModuleContinuesFromTheSamePoint() throws DataCorruptionException {
        Random r = new Random(43);
        for (LogicFunction f : LogicFunction.values()) {
            LogicModule kept = LogicModule.of(f).adjusted(-7);
            LogicModule saved = kept;
            for (int i = 0; i < 2000; i++) {
                int a = r.nextInt(6) == 0 ? r.nextInt(16) : 0;
                int b = r.nextInt(9) == 0 ? r.nextInt(16) : 0;
                saved = LogicModule.fromStored(saved.function().name(), saved.adjustment(), saved.memory());
                int out = kept.tick(a, b);
                assertEquals(out, saved.tick(a, b), f + " no passo " + i);
                assertTrue(out >= 0 && out <= 15);
            }
        }
        LogicModule.Memory none = new LogicModule.Memory(false, 0, false);
        assertThrows(DataCorruptionException.class, () -> LogicModule.fromStored("MAGIC", 1, none));
        assertThrows(DataCorruptionException.class, () -> LogicModule.fromStored("LATCH", 0, none));
        assertThrows(DataCorruptionException.class, () -> LogicModule.fromStored("PULSE", 1, new LogicModule.Memory(true, -1, false)));
        assertThrows(DataCorruptionException.class, () -> LogicModule.fromStored("SEQUENCE", 1, new LogicModule.Memory(false, 99, false)));
    }

    @Test
    void adjustmentWrapsAroundAndIsIgnoredWhenUseless() {
        LogicModule m = LogicModule.of(LogicFunction.ON_DELAY);
        assertEquals(1, m.adjusted(8).adjustment());
        assertEquals(15, m.adjusted(-8).adjustment());
        assertEquals(600.0, m.adjusted(7).seconds(), 0.0);
        LogicModule latch = LogicModule.of(LogicFunction.LATCH);
        assertSame(latch, latch.adjusted(1));
    }

    /** Sensor, logica e embreagem: o motor so pega a carga depois de embalar, e sem ficar batendo. */
    @Test
    void engineStartsUnloadedAndThenEngagesOnce() {
        GridPos engine = new GridPos(0, 0, 0);
        GridPos clutch = new GridPos(1, 0, 0);
        GridPos load = new GridPos(2, 0, 0);
        ShaftGrid grid = new ShaftGrid(5);
        grid.add(engine, NodeSpec.source(new TorqueSource(2000, 30, 1000, 0.3, 50_000), 50_000, 1).withInertia(20), Set.of(Face.EAST));
        grid.add(clutch, NodeSpec.passive().withInertia(4), Set.of(Face.WEST, Face.EAST), Map.of(Face.EAST, Transmission.RELEASED));
        grid.add(load, NodeSpec.load(new LoadProfile(150, 5, 0)).withInertia(60), Set.of(Face.WEST));
        SensorSettings sensor = new SensorSettings(Quantity.ROTATION_SPEED, SensorSettings.Mode.ABOVE, 200);
        LogicModule latch = LogicModule.of(LogicFunction.LATCH);
        int signal = 0;
        int changes = 0;
        boolean engaged = false;
        for (int i = 0; i < 1200; i++) {
            double rpm = Rotation.radPerSecondToRpm(grid.state(engine).omega());
            signal = sensor.signal(rpm, signal);
            boolean want = latch.tick(signal, 0) > 0;
            if (want != engaged) {
                assertTrue(rpm >= 200);
                engaged = want;
                changes++;
                grid.setTransmission(clutch, Face.EAST, engaged ? Transmission.DIRECT : Transmission.RELEASED);
            }
            grid.advance(0.05);
        }
        assertEquals(1, changes);
        assertTrue(Rotation.radPerSecondToRpm(grid.state(load).omega()) > 150);
    }
}
