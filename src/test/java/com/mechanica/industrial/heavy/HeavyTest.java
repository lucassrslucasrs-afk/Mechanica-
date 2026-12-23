package com.mechanica.industrial.heavy;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.heavy.CraneProgram.Spot;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.industrial.machine.MachineStep;
import com.mechanica.industrial.machine.ShaftMachine;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HeavyTest {
    private static final double TICK = 0.05;

    /** Maquina com um motor de 15 kW direto no eixo. */
    private static final class Rig {
        final ShaftMachine machine;
        final MechanicalNetwork net = new MechanicalNetwork(4);
        final int node;
        final ArmProgram program;
        MachineStep last;
        double farthestJump;
        ArmPose pose;

        Rig(ShaftMachine machine, ArmProgram program, double watts) {
            this.machine = machine;
            this.program = program;
            this.pose = program.pose();
            int engine = net.addNode(NodeSpec.source(EngineSpec.STANDARD.torque(), watts, 1).withInertia(20).withFriction(new Friction(5, 0.1)));
            node = net.addNode(NodeSpec.passive().withInertia(10).withFriction(new Friction(3, 0.05)));
            net.connect(engine, node, 1.0);
        }

        void run(double seconds) {
            for (int i = 0; i < seconds / TICK; i++) {
                net.advance(TICK);
                last = machine.tick(program, net.state(node), 293.15, 1.0, TICK);
                net.setLoad(node, machine.load());
                program.follow(last.progress());
                ArmPose now = program.pose();
                farthestJump = Math.max(farthestJump, now.distance(pose));
                pose = now;
            }
        }
    }

    private static final class Pit implements ExcavatorProgram.Ground {
        final Map<String, Double> blocks = new HashMap<>();
        int bucket;
        int stored;
        boolean room = true;
        int lastLayer;
        boolean ordered = true;

        Pit(ExcavatorSize s, double hardness) {
            for (int x = -s.side() / 2; x <= s.side() / 2; x++) {
                for (int z = 1; z <= s.side(); z++) {
                    for (int y = 1; y <= s.depth(); y++) {
                        blocks.put(x + " " + z + " " + y, hardness);
                    }
                }
            }
        }

        @Override
        public double hardness(int side, int front, int down) {
            return blocks.getOrDefault(side + " " + front + " " + down, Double.NaN);
        }

        @Override
        public boolean dig(int side, int front, int down) {
            blocks.remove(side + " " + front + " " + down);
            ordered &= down >= lastLayer;
            lastLayer = down;
            bucket++;
            return true;
        }

        @Override
        public int bucketBlocks() {
            return bucket;
        }

        @Override
        public boolean canDump() {
            return room;
        }

        @Override
        public void dump() {
            stored += bucket;
            bucket = 0;
        }
    }

    @Test
    void excavatorEmptiesThePitFromTheTopAndRests() {
        Pit pit = new Pit(ExcavatorSize.SMALL, 0.5);
        ExcavatorProgram program = new ExcavatorProgram(pit, ExcavatorSize.SMALL);
        Rig rig = new Rig(new ShaftMachine(HeavySpecs.EXCAVATOR, HeavySpecs.RATED_OMEGA, MachineStatus.fresh(293.15)), program, 15_000);
        rig.run(20);
        assertTrue(pit.stored > 0, "nada em 20 s");
        assertTrue(rig.farthestJump < 1.5, "" + rig.farthestJump); // o braco anda, nao pula
        rig.run(300);
        assertEquals(0, pit.blocks.size());
        assertEquals(ExcavatorSize.SMALL.cells(), pit.stored);
        assertTrue(pit.ordered);
        assertEquals(MachineIssue.Kind.NO_INPUT, rig.last.issue().kind());
        assertEquals(ExcavatorProgram.HOME, rig.pose);
        assertEquals(1.0, program.explored());
        // cai areia de novo na cava
        pit.blocks.put("0 2 3", 0.5);
        pit.lastLayer = 0;
        program.look();
        rig.run(30);
        assertEquals(ExcavatorSize.SMALL.cells() + 1, pit.stored);
    }

    @Test
    void harderGroundTakesLongerAndAFullMachineWaits() {
        int[] dug = new int[2];
        for (int i = 0; i < 2; i++) {
            Pit pit = new Pit(ExcavatorSize.MEDIUM, i == 0 ? 0.5 : 3.0);
            Rig rig = new Rig(new ShaftMachine(HeavySpecs.EXCAVATOR, HeavySpecs.RATED_OMEGA, MachineStatus.fresh(293.15)),
                    new ExcavatorProgram(pit, ExcavatorSize.MEDIUM), 15_000);
            rig.run(120);
            dug[i] = ExcavatorSize.MEDIUM.cells() - pit.blocks.size();
            pit.room = false;
            rig.run(120);
            assertEquals(MachineIssue.Kind.OUTPUT_FULL, rig.last.issue().kind());
            assertEquals(ExcavatorProgram.BUCKET, pit.bucket);
        }
        assertTrue(dug[1] > 5 && dug[0] > 1.5 * dug[1], dug[0] + " e " + dug[1]);
    }

    @Test
    void withoutPowerNothingMoves() {
        Pit pit = new Pit(ExcavatorSize.SMALL, 0.5);
        Rig rig = new Rig(new ShaftMachine(HeavySpecs.EXCAVATOR, HeavySpecs.RATED_OMEGA, MachineStatus.fresh(293.15)),
                new ExcavatorProgram(pit, ExcavatorSize.SMALL), 0);
        rig.run(10);
        assertEquals(ExcavatorProgram.HOME, rig.pose);
        assertTrue(rig.last.state() != MachineState.OPERATING);
    }

    /** Todo canto da cava esta ao alcance do braco, e a ponta chega onde a pose diz. */
    @Test
    void armReachesEveryCorner() {
        for (ExcavatorSize s : ExcavatorSize.values()) {
            for (int side = -s.side() / 2; side <= s.side() / 2; side++) {
                for (int front = 1; front <= s.side(); front++) {
                    for (double y = -s.depth(); y <= 0; y += 0.5) {
                        double reach = Math.hypot(side, front);
                        assertTrue(Math.hypot(reach, y - ArmGeometry.SHOULDER) <= s.boom() + s.stick(), s + " " + side + " " + front + " " + y);
                        ArmGeometry.Angles a = ArmGeometry.solve(reach, y, s.boom(), s.stick());
                        if (Math.hypot(reach, y - ArmGeometry.SHOULDER) > Math.abs(s.boom() - s.stick())) {
                            assertEquals(reach, s.boom() * Math.cos(a.boom()) + s.stick() * Math.cos(a.stick()), 1e-6);
                            assertEquals(y, ArmGeometry.SHOULDER + s.boom() * Math.sin(a.boom()) + s.stick() * Math.sin(a.stick()), 1e-6);
                        }
                    }
                }
            }
        }
    }

    private static final class Port implements CraneProgram.Yard {
        final Map<Spot, Double> blocks = new HashMap<>();
        final Set<Spot> used = new HashSet<>();
        double hanging;

        @Override
        public double load(Spot at) {
            return blocks.getOrDefault(at, Double.NaN);
        }

        @Override
        public boolean isFree(Spot at) {
            return !blocks.containsKey(at);
        }

        @Override
        public double hanging() {
            return hanging;
        }

        @Override
        public boolean grab(Spot at) {
            hanging = blocks.remove(at);
            return true;
        }

        @Override
        public boolean release(Spot at) {
            blocks.put(at, hanging);
            hanging = 0;
            return true;
        }
    }

    private static final Spot A = new Spot(5, 0, 0);
    private static final Spot B = new Spot(-3, 0, 4);

    private static Rig crane(Port port, int mast) {
        CraneProgram program = new CraneProgram(port);
        program.setMast(mast);
        program.setRoute(A, B);
        return new Rig(new ShaftMachine(HeavySpecs.CRANE, HeavySpecs.RATED_OMEGA, MachineStatus.fresh(293.15)), program, 15_000);
    }

    @Test
    void craneMovesAndStacksLoads() {
        Port port = new Port();
        Rig rig = crane(port, 6);
        rig.run(5);
        assertEquals(MachineIssue.Kind.NO_INPUT, rig.last.issue().kind());
        for (int i = 0; i < CraneProgram.STACK; i++) {
            port.blocks.put(A, 300.0 + i);
            rig.run(40);
            assertEquals(300.0 + i, port.blocks.get(new Spot(B.x(), i, B.z())).doubleValue(), "carga " + i);
            assertTrue(port.isFree(A));
        }
        assertTrue(rig.farthestJump < 2, "" + rig.farthestJump);
        port.blocks.put(A, 100.0);
        rig.run(40);
        assertEquals(100.0, port.blocks.get(A).doubleValue()); // pilha cheia: nem pega
        assertTrue(((CraneProgram) rig.program).destinationFull());
    }

    @Test
    void heavyLoadsAreSlowerAndTooHeavyOnesStayPut() {
        double[] seconds = new double[2];
        for (int i = 0; i < 2; i++) {
            Port port = new Port();
            Rig rig = crane(port, 6);
            rig.run(10);
            port.blocks.put(A, i == 0 ? 50.0 : 1_900.0);
            while (port.isFree(B) && seconds[i] < 200) {
                rig.run(1);
                seconds[i]++;
            }
        }
        assertTrue(seconds[1] > 1.5 * seconds[0] && seconds[1] < 200, seconds[0] + " e " + seconds[1]);
    }

    /** O destino e ocupado com a carga no ar: ela vai para cima da pilha, ou espera. */
    @Test
    void aTakenPlaceDoesNotCrushAnything() {
        Port port = new Port();
        Rig rig = crane(port, 6);
        port.blocks.put(A, 200.0);
        for (int i = 0; i < 400 && port.hanging == 0; i++) {
            rig.run(TICK);
        }
        assertTrue(port.hanging > 0);
        port.blocks.put(B, 1.0);
        rig.run(60);
        assertEquals(1.0, port.blocks.get(B).doubleValue());
        assertEquals(200.0, port.blocks.get(new Spot(B.x(), 1, B.z())).doubleValue());
    }

    @Test
    void routeMustFitTheMast() {
        assertEquals(CraneProgram.Problem.NONE, CraneProgram.check(A, 3));
        assertEquals(CraneProgram.Problem.TOO_FAR, CraneProgram.check(new Spot(8, 0, 0), 3));
        assertEquals(CraneProgram.Problem.TOO_CLOSE, CraneProgram.check(new Spot(0, 3, 0), 3));
        assertEquals(CraneProgram.Problem.TOO_HIGH, CraneProgram.check(new Spot(3, 3, 0), 3));
        assertEquals(CraneProgram.Problem.TOO_LOW, CraneProgram.check(new Spot(3, -17, 0), 3));
        Port port = new Port();
        port.blocks.put(A, 100.0);
        Rig rig = crane(port, 2);
        rig.run(20);
        assertEquals(100.0, port.blocks.get(A).doubleValue());
        assertFalse(((CraneProgram) rig.program).ready());
    }
}
