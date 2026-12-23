package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.machine.*;
import com.mechanica.industrial.processing.*;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.NodeState;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProcessingTest {
    // valores dos arquivos do Modulo 07
    private static final PhysicalProperties STONE = new PhysicalProperties(2700, 6, 15, 2.5, 1e-7, 790, 800, 0.45);
    private static final PhysicalProperties IRON = new PhysicalProperties(7870, 4, 350, 80, 1e7, 449, 800, 0.5);
    private static final PhysicalProperties COAL = new PhysicalProperties(1300, 1.5, 5, 0.3, 1, 1260, 550, 0.1);
    private static final PhysicalProperties WOOD = new PhysicalProperties(700, 2, 90, 0.17, 1e-13, 1700, 450, 0.15);
    private static final PhysicalProperties DIAMOND = new PhysicalProperties(3510, 10, 2800, 2200, 1e-13, 509, 900, 1);

    private static ProcessDefinition def(ProcessKind k, double volume, double feed, double product, double strain) {
        return new ProcessDefinition(k.id(), List.of(new ProcessDefinition.Ingredient("minecraft:stone", 1)),
                List.of(new ProcessDefinition.Product("minecraft:gravel", 1, 1)), "mechanica:stone", ProcessDefinition.Custom.NONE, volume, feed, product, strain);
    }

    private static MachineWork.Job job(ProcessKind k, PhysicalProperties m) {
        return ProcessMath.job("x", k, def(k, 1, 300, 30, 0.3), m);
    }

    private static boolean handles(ProcessKind k, PhysicalProperties m) {
        return job(k, m).strengthPascals() <= k.spec().strengthPascals();
    }

    @Test
    void eachMachineHasItsMaterials() {
        assertTrue(handles(ProcessKind.CRUSHER, STONE));
        assertTrue(handles(ProcessKind.CRUSHER, COAL));
        assertFalse(handles(ProcessKind.CRUSHER, IRON)); // metal amassa, nao quebra
        assertFalse(handles(ProcessKind.CRUSHER, DIAMOND));
        assertTrue(handles(ProcessKind.SHREDDER, WOOD));
        assertTrue(handles(ProcessKind.SHREDDER, IRON));
        assertFalse(handles(ProcessKind.SHREDDER, STONE)); // cega as laminas
        assertTrue(handles(ProcessKind.GRINDER, STONE));
        assertFalse(handles(ProcessKind.GRINDER, WOOD));
        assertTrue(handles(ProcessKind.PRESS, IRON));
        assertFalse(handles(ProcessKind.PRESS, DIAMOND));
        assertFalse(handles(ProcessKind.PRESS, STONE)); // duro demais para as ferramentas
        assertTrue(handles(ProcessKind.MIXER, DIAMOND));
    }

    @Test
    void energyFollowsTheMaterialAndTheTransformation() {
        // Bond: granito de 300 mm para 30 mm gasta ~0,6 kWh/t
        double perTonne = job(ProcessKind.CRUSHER, STONE).joules() / ProcessMath.ENERGY_SCALE / 2.7 / 3.6e6;
        assertEquals(0.6, perTonne, 0.05);
        assertTrue(job(ProcessKind.CRUSHER, COAL).joules() < 0.3 * job(ProcessKind.CRUSHER, STONE).joules());
        double coarse = ProcessMath.job("a", ProcessKind.GRINDER, def(ProcessKind.GRINDER, 1, 30, 3, 0), STONE).joules();
        double fine = ProcessMath.job("a", ProcessKind.GRINDER, def(ProcessKind.GRINDER, 1, 30, 0.3, 0), STONE).joules();
        assertTrue(fine > 3 * coarse);
        assertEquals(2 * job(ProcessKind.PRESS, IRON).joules(),
                ProcessMath.job("a", ProcessKind.PRESS, def(ProcessKind.PRESS, 1, 0, 0, 0.6), IRON).joules(), 1e-6);
        assertEquals(2700, job(ProcessKind.MIXER, STONE).massKg(), 0);
    }

    /** Motor ligado direto na maquina. */
    private static final class Plant implements MachineWork {
        final ShaftGrid grid = new ShaftGrid(10);
        final GridPos engine = new GridPos(0, 0, 0);
        final GridPos pos = new GridPos(1, 0, 0);
        final ShaftMachine machine;
        final Job job;
        int in;
        int out;
        int room = 1_000_000;
        LoadProfile applied;
        MachineStep last;
        double absorbed;
        double used;

        Plant(ProcessKind kind, PhysicalProperties m, int items, double inputWatts) {
            machine = new ShaftMachine(kind.spec(), kind.ratedOmega(), MachineStatus.fresh(293));
            // metal vem em lingotes, pedra em blocos
            job = ProcessMath.job("x", kind, def(kind, m == IRON ? 1.0 / 9 : 1, 300, 30, 0.3), m);
            in = items;
            grid.add(engine, NodeSpec.source(EngineSpec.STANDARD.torque(), inputWatts, 1).withInertia(20).withFriction(new Friction(5, 0.1)), Set.of(Face.EAST));
            grid.add(pos, NodeSpec.passive().withInertia(10), Set.of(Face.WEST));
        }

        void run(double seconds) {
            for (int i = 0; i < seconds * 20; i++) {
                NodeState s = grid.state(pos);
                if (applied != null) {
                    absorbed += Math.max(0, -s.powerWatts()) * 0.05;
                }
                last = machine.tick(this, s, 293, 1, 0.05);
                used += last.usedJoules();
                if (!Objects.equals(machine.load(), applied)) {
                    applied = machine.load();
                    grid.setLoad(pos, applied);
                }
                grid.advance(0.05);
            }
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

    @Test
    void crusherRunsOnTheShaftAndStopsWeighingWhenDone() {
        Plant p = new Plant(ProcessKind.CRUSHER, STONE, 5, 50_000);
        p.run(20);
        assertTrue(p.out >= 1 && p.out < 5, "" + p.out);
        double loaded = p.grid.state(p.pos).omega();
        p.run(120);
        assertEquals(5, p.out);
        assertEquals(MachineIssue.Kind.NO_INPUT, p.last.issue().kind());
        assertTrue(p.applied == null);
        assertTrue(p.grid.state(p.pos).omega() > loaded + 1); // solto, gira mais rapido
        assertEquals(5 * p.job.joules(), p.used, 1);
        assertTrue(p.used <= p.absorbed + 1e-6, p.used + " > " + p.absorbed); // nada de energia de graca
        assertTrue(p.absorbed < 1.5 * p.used, p.absorbed + " / " + p.used);
    }

    @Test
    void harderMaterialWeighsMoreAndTooHardIsRefused() {
        Plant coal = new Plant(ProcessKind.CRUSHER, COAL, 1000, 50_000);
        Plant stone = new Plant(ProcessKind.CRUSHER, STONE, 1000, 50_000);
        coal.run(60);
        stone.run(60);
        assertTrue(coal.out > 2 * stone.out);
        assertTrue(coal.applied.staticTorque() < stone.applied.staticTorque());
        Plant iron = new Plant(ProcessKind.CRUSHER, IRON, 5, 50_000);
        iron.run(20);
        assertEquals(0, iron.out);
        assertEquals(MachineState.OVERLOADED, iron.last.state());
        assertEquals(MachineIssue.Kind.TOO_HARD, iron.last.issue().kind());
    }

    @Test
    void weakOrStoppedShaftIsReported() {
        Plant none = new Plant(ProcessKind.PRESS, IRON, 5, 0);
        none.run(5);
        assertEquals(MachineIssue.Kind.CONDITION_LOW, none.last.issue().kind());
        assertEquals(0, none.out);
        Plant weak = new Plant(ProcessKind.PRESS, IRON, 5000, 8_000); // 2,4 kW para uma prensa de 6 kW
        Plant strong = new Plant(ProcessKind.PRESS, IRON, 5000, 50_000);
        weak.run(3000);
        strong.run(3000);
        assertTrue(weak.out < strong.out && weak.out > 0, weak.out + " / " + strong.out);
        Plant full = new Plant(ProcessKind.CRUSHER, STONE, 50, 50_000);
        full.room = 2;
        full.run(120);
        assertEquals(2, full.out);
        assertEquals(MachineState.BLOCKED, full.last.state());
    }

    @Test
    void oneEngineDrivesEveryKindForHoursWithoutOverheating() {
        for (ProcessKind k : ProcessKind.values()) {
            PhysicalProperties m = k == ProcessKind.PRESS || k == ProcessKind.SHREDDER ? IRON : k == ProcessKind.COMPACTOR ? WOOD : STONE;
            Plant p = new Plant(k, m, 1_000_000, 50_000);
            p.run(3600);
            assertTrue(p.out > 3, k + " " + p.out);
            assertEquals(MachineState.OPERATING, p.last.state(), k + " " + p.last);
            assertTrue(p.machine.machine().kelvin() < 440, k + " " + p.machine.machine().kelvin());
        }
    }

    // ---------- receitas ----------

    private record Pile(String id, String tag, int count) implements ProcessInputs.Slot {
        @Override
        public boolean matches(String item) {
            return item.equals(id) || item.equals("#" + tag);
        }
    }

    private static ProcessDefinition.Ingredient need(String item, int n) {
        return new ProcessDefinition.Ingredient(item, n);
    }

    @Test
    void ingredientsAreTakenFromSeveralSlots() {
        List<Pile> slots = List.of(new Pile("sand", "s", 3), new Pile("gravel", "g", 5), new Pile("sand", "s", 4));
        assertArray(new int[] {3, 2, 2}, ProcessInputs.plan(List.of(need("sand", 5), need("#g", 2)), slots).orElseThrow());
        assertTrue(ProcessInputs.plan(List.of(need("sand", 8)), slots).isEmpty());
        assertTrue(ProcessInputs.plan(List.of(need("sand", 5), need("#s", 3)), slots).isEmpty()); // o mesmo item nao conta duas vezes
    }

    private static void assertArray(int[] a, int[] b) {
        assertEquals(java.util.Arrays.toString(a), java.util.Arrays.toString(b));
    }

    @Test
    void badDefinitionsAreExplained() {
        assertTrue(def(ProcessKind.CRUSHER, 1, 300, 30, 0).validate().isEmpty());
        assertFalse(def(ProcessKind.CRUSHER, 1, 30, 300, 0).validate().isEmpty());
        assertFalse(def(ProcessKind.PRESS, 1, 0, 0, 0).validate().isEmpty());
        assertFalse(def(ProcessKind.MIXER, 0, 0, 0, 0).validate().isEmpty());
        ProcessDefinition bad = new ProcessDefinition("forno", List.of(need("Pedra!", 0)), List.of(new ProcessDefinition.Product("#a:b", 1, 2)), "",
                ProcessDefinition.Custom.NONE, 1, 0, 0, 0);
        assertEquals(4, bad.validate().size());
    }
}
