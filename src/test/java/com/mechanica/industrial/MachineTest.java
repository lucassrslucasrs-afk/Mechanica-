package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.industrial.machine.*;
import com.mechanica.materials.component.ComponentKind;
import com.mechanica.materials.wear.WearProfile;
import com.mechanica.materials.wear.WearState;
import com.mechanica.thermal.ThermalSpec;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MachineTest {
    private static final double DT = 0.05;
    private static final MachineEnvironment ROOM = MachineEnvironment.simple(293, 1);

    /** Entrada e saida contadas. */
    private static final class Bench implements MachineWork {
        int in;
        int out;
        int room = 1000;
        Job job = new Job("a", 1000, 2, 50e6);

        Bench(int in) {
            this.in = in;
        }

        @Override
        public Optional<Job> next() {
            return in > 0 ? Optional.of(job) : Optional.empty();
        }

        @Override
        public boolean hasRoom(Job j) {
            return out < room;
        }

        @Override
        public void complete(Job j) {
            in--;
            out++;
        }
    }

    private static Machine machine(MachineSpec s) {
        return new Machine(s, MachineStatus.fresh(293));
    }

    private static void expect(MachineStep s, MachineState state, MachineIssue.Kind kind) {
        assertEquals(state, s.state());
        assertEquals(kind, s.issue().kind());
        assertEquals(0, s.usedJoules(), 0);
    }

    @Test
    void simplestMachineOnlyNeedsPower() {
        Machine m = machine(MachineSpec.builder(1000).build());
        Bench b = new Bench(3);
        double used = 0;
        for (int i = 0; i < 100; i++) {
            used += m.tick(ROOM, b, 1e6, DT).usedJoules();
        }
        assertEquals(3, b.out);
        assertEquals(3000, used, 1e-6); // 1000 J cada, nem mais nem menos
        expect(m.tick(ROOM, b, 1e6, DT), MachineState.IDLE, MachineIssue.Kind.NO_INPUT);
        assertEquals(293, m.kelvin(), 0);
        assertEquals(0, m.wear().wear(), 0);
    }

    @Test
    void speedFollowsPowerAndThrottle() {
        Machine m = machine(MachineSpec.builder(1000).control(MachineControl.THROTTLE).build());
        assertEquals(50, m.tick(ROOM, new Bench(1), 1e6, DT).usedJoules(), 1e-9);
        assertEquals(20, m.tick(ROOM, new Bench(1), 20, DT).usedJoules(), 1e-9);
        m.setThrottle(0.5);
        MachineStep s = m.tick(ROOM, new Bench(1), 1e6, DT);
        assertEquals(25, s.usedJoules(), 1e-9);
        assertEquals(0.095, s.progress(), 1e-9);
        // maquina forte termina varios lotes por tick, com teto
        Bench many = new Bench(100);
        assertEquals(Machine.MAX_JOBS_PER_TICK, machine(MachineSpec.builder(1e9).build()).tick(ROOM, many, 1e9, DT).completed());
    }

    @Test
    void everyStandardStateHasAReason() {
        MachineSpec spec = MachineSpec.builder(1000).minPower(0.5).capacity(5, 100e6).component(ComponentKind.BEARING, 2)
                .condition(OperatingCondition.between(Quantity.ROTATION_SPEED, 50, 200))
                .thermal(new MachineThermal(new ThermalSpec(1000, 1), 400, 0.5)).wear(new WearProfile(3600)).build();
        Machine m = machine(spec);
        Bench b = new Bench(5);
        MachineEnvironment good = env(100, 2);
        expect(m.tick(env(100, 1), b, 1e6, DT), MachineState.BLOCKED, MachineIssue.Kind.MISSING_COMPONENT);
        MachineStep slow = m.tick(env(20, 2), b, 1e6, DT);
        expect(slow, MachineState.IDLE, MachineIssue.Kind.CONDITION_LOW);
        assertEquals(Quantity.ROTATION_SPEED, slow.issue().quantity());
        expect(m.tick(env(300, 2), b, 1e6, DT), MachineState.OVERLOADED, MachineIssue.Kind.CONDITION_HIGH);
        expect(m.tick(good, b, 20, DT), MachineState.IDLE, MachineIssue.Kind.LOW_POWER);
        assertEquals(MachineState.OPERATING, m.tick(good, b, 1e6, DT).state());
        b.room = 0;
        MachineStep full = m.tick(good, b, 1e6, DT);
        expect(full, MachineState.BLOCKED, MachineIssue.Kind.OUTPUT_FULL);
        assertEquals(0.05, full.progress(), 1e-9); // o progresso espera
        b.room = 10;
        b.job = new MachineWork.Job("duro", 1000, 1, 200e6);
        expect(m.tick(good, b, 1e6, DT), MachineState.OVERLOADED, MachineIssue.Kind.TOO_HARD);
        b.job = new MachineWork.Job("grande", 1000, 6, 1);
        expect(m.tick(good, b, 1e6, DT), MachineState.OVERLOADED, MachineIssue.Kind.TOO_MUCH_MATERIAL);
        m.setOn(false);
        expect(m.tick(good, b, 1e6, DT), MachineState.OFF, MachineIssue.Kind.SWITCHED_OFF);
        Machine old = new Machine(spec, new MachineStatus(true, 1, 293, false, "", 0, new WearState(1, 0, 0)));
        expect(old.tick(good, b, 1e6, DT), MachineState.DAMAGED, MachineIssue.Kind.WORN_OUT);
        old.repair(0.5);
        b.job = new MachineWork.Job("a", 1000, 1, 1);
        assertEquals(MachineState.OPERATING, old.tick(good, b, 1e6, DT).state());
    }

    private static MachineEnvironment env(double rpm, int bearings) {
        return new MachineEnvironment(Map.of(Quantity.ROTATION_SPEED, rpm), Map.of(ComponentKind.BEARING, bearings), 293, 1);
    }

    @Test
    void overheatsStopsAndRestartsAfterCooling() {
        Machine m = machine(MachineSpec.builder(1000).thermal(new MachineThermal(new ThermalSpec(1000, 2), 400, 0.5)).build());
        Bench b = new Bench(1_000_000);
        int trips = 0;
        boolean hot = false;
        double lowest = 1000;
        for (int i = 0; i < 20 * 3600; i++) {
            MachineStep s = m.tick(ROOM, b, 1e6, DT);
            boolean now = s.state() == MachineState.OVERHEATED;
            if (now && !hot) {
                trips++;
            }
            if (!now && hot) {
                lowest = Math.min(lowest, m.kelvin());
            }
            hot = now;
            assertTrue(m.kelvin() < 401);
        }
        assertTrue(trips > 1 && trips < 100, "" + trips); // para e volta, sem piscar a cada tick
        assertEquals(360, lowest, 1);
    }

    @Test
    void wearWastesEnergyAndEndsTheMachine() {
        MachineSpec spec = MachineSpec.builder(1000).wear(new WearProfile(100)).build();
        Machine worn = new Machine(spec, new MachineStatus(true, 1, 293, false, "", 0, new WearState(0.9, 0, 0)));
        assertTrue(worn.tick(ROOM, new Bench(1), 1e6, DT).progress() < 0.04);
        Machine m = machine(spec);
        Bench b = new Bench(1000);
        double used = 0;
        for (int i = 0; i < 20 * 300; i++) {
            used += m.tick(ROOM, b, 1e6, DT).usedJoules();
        }
        assertEquals(MachineState.DAMAGED, m.tick(ROOM, b, 1e6, DT).state());
        assertEquals(100_000, used, 200); // vida de 100 s a plena carga
        assertTrue(b.out < 100);
    }

    @Test
    void changingTheMaterialRestartsTheBatchAndSavingKeepsIt() throws DataCorruptionException {
        MachineSpec spec = MachineSpec.builder(1000).build();
        Machine m = machine(spec);
        Bench b = new Bench(2);
        m.tick(ROOM, b, 1e6, DT);
        MachineStatus s = m.status();
        Machine loaded = new Machine(spec, MachineStatus.fromStored(s.on(), s.throttle(), s.kelvin(), s.tripped(), s.job(), s.progressJoules(), s.wear()));
        assertEquals(0.1, loaded.tick(ROOM, b, 1e6, DT).progress(), 1e-9);
        b.job = new MachineWork.Job("b", 1000, 1, 1);
        assertEquals(0.05, loaded.tick(ROOM, b, 1e6, DT).progress(), 1e-9);
        assertThrows(DataCorruptionException.class, () -> MachineStatus.fromStored(true, 2, 293, false, "", 0, s.wear()));
        assertThrows(DataCorruptionException.class, () -> MachineStatus.fromStored(true, 1, Double.NaN, false, "", 0, s.wear()));
    }

    @Test
    void declarationsAreValidated() {
        MachinePort p = MachinePort.input("x", MachinePort.Medium.ITEM, 64);
        assertThrows(IllegalArgumentException.class, () -> MachineSpec.builder(1).port(p).port(p).build());
        assertThrows(IllegalArgumentException.class, () -> MachineSpec.builder(0).build());
        assertThrows(UnsupportedOperationException.class, () -> machine(MachineSpec.builder(1).build()).setThrottle(0.5));
        MachineSpec s = MachineSpec.builder(1).port(p).port(MachinePort.output("y", MachinePort.Medium.MECHANICAL, 0)).build();
        assertEquals(1, s.inputs().size());
        assertEquals("y", s.outputs().get(0).name());
        for (MachineIssue.Kind k : MachineIssue.Kind.values()) {
            if (k != MachineIssue.Kind.CONDITION_LOW && k != MachineIssue.Kind.CONDITION_HIGH) {
                assertTrue(MachineIssue.of(k).state() != MachineState.OPERATING);
            }
        }
    }
}
