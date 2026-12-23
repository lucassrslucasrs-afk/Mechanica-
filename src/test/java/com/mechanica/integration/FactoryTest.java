package com.mechanica.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.engine.FuelEngine;
import com.mechanica.industrial.engine.FuelEngineSpecs;
import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineEnvironment;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.machine.ShaftMachine;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.storage.transport.Belt;
import com.mechanica.storage.transport.TransportKind;
import com.mechanica.storage.transport.TransportPhysics;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Fabricas inteiras: motores, eixos, esteiras e maquinas juntos, na mesma ordem de um tick do jogo. Cada linha tem um motor que
 * move uma esteira; ela leva minerio de um deposito ate dois moedores.
 */
class FactoryTest {
    private static final double DT = 0.05;
    private static final int TICKS_PER_MINUTE = 1200;
    private static final double ROOM = 293;
    private static final double COAL = 4e6;
    private static final Set<Face> SIDES = EnumSet.of(Face.NORTH, Face.SOUTH, Face.EAST, Face.WEST);
    private static final int BELTS = 6;
    private static final int GRINDERS = 2;
    private static final int STACK = 64;

    /** Um moedor com compartimento de entrada e de saida. */
    private static final class Grinder implements MachineWork {
        /** Ferro bruto, com os numeros da receita de verdade. */
        private static final Job JOB = new Job("raw_iron", 157_000, 0.3, 171e6);
        final GridPos pos;
        ShaftMachine machine;
        LoadProfile applied;
        int input;
        int output;
        double received;

        Grinder(GridPos pos, MachineStatus status) {
            this.pos = pos;
            this.machine = new ShaftMachine(ProcessKind.GRINDER.spec(), ProcessKind.GRINDER.ratedOmega(), status);
        }

        @Override
        public Optional<Job> next() {
            return input > 0 ? Optional.of(JOB) : Optional.empty();
        }

        @Override
        public Optional<MachineIssue> refusal(Job job) {
            return Optional.empty();
        }

        @Override
        public boolean hasRoom(Job job) {
            return output < STACK;
        }

        @Override
        public void complete(Job job) {
            input--;
            output++;
        }
    }

    private static final class Line implements FuelSupply {
        final int z;
        final List<Belt<Integer>> belts = new ArrayList<>();
        final List<Grinder> grinders = new ArrayList<>();
        FuelEngine engine;
        double inputWatts;
        double burnt;
        int coal;
        int coalAtStart;
        int ore;
        int nextParcel;

        Line(int z, int coal, int ore) {
            this.z = z;
            this.coal = coal;
            this.coalAtStart = coal;
            this.ore = ore;
            this.engine = new FuelEngine(new Machine(FuelEngineSpecs.MACHINE, MachineStatus.fresh(ROOM)), EngineSpec.STANDARD, FireboxState.EMPTY);
            for (int i = 0; i < BELTS; i++) {
                belts.add(new Belt<>());
            }
            for (int i = 0; i < GRINDERS; i++) {
                grinders.add(new Grinder(new GridPos(BELTS, 0, z + (i == 0 ? 1 : -1)), MachineStatus.fresh(ROOM)));
            }
        }

        GridPos enginePos() {
            return new GridPos(0, 0, z);
        }

        GridPos belt(int i) {
            return new GridPos(1 + i, 0, z);
        }

        void join(ShaftGrid grid) {
            grid.add(enginePos(), NodeSpec.source(EngineSpec.STANDARD.torque(), 0, 1).withInertia(20).withFriction(new Friction(5, 0.1)), Set.of(Face.EAST));
            inputWatts = 0;
            for (int i = 0; i < BELTS; i++) {
                grid.add(belt(i), TransportPhysics.node(null), SIDES);
            }
            for (Grinder g : grinders) {
                g.applied = null;
                grid.add(g.pos, NodeSpec.passive().withInertia(10).withFriction(new Friction(3, 0.05)), Set.of(g.pos.z() > z ? Face.NORTH : Face.SOUTH));
            }
        }

        @Override
        public Optional<FuelSpec> peek() {
            return coal > 0 ? Optional.of(new FuelSpec(FuelKind.COAL, COAL)) : Optional.empty();
        }

        @Override
        public void take() {
            coal--;
        }

        void tick(ShaftGrid grid, long time) {
            FuelEngine.Step step = engine.tick(MachineEnvironment.simple(ROOM, 1), this, grid.state(enginePos()), DT);
            burnt += step.fuelJoules();
            if (step.inputWatts() != inputWatts) {
                inputWatts = step.inputWatts();
                grid.setInputPower(enginePos(), inputWatts);
            }
            double move = TransportPhysics.speed(TransportKind.CONVEYOR, grid.state(belt(0)).omega()) * DT;
            if (ore > 0 && belts.get(0).enter(1, 0, 0, time)) {
                ore--;
            }
            for (int i = 0; i < BELTS; i++) {
                int here = i;
                belts.get(i).advance(move, time, (parcel, over) -> deliver(here, parcel, over, time) ? null : parcel);
            }
            for (Grinder g : grinders) {
                double before = g.machine.machine().totals().receivedJoules();
                g.machine.tick(g, grid.state(g.pos), ROOM, 1, DT);
                g.received += g.machine.machine().totals().receivedJoules() - before;
                if (!Objects.equals(g.machine.load(), g.applied)) {
                    g.applied = g.machine.load();
                    grid.setLoad(g.pos, g.applied);
                }
            }
        }

        private boolean deliver(int from, Integer parcel, double over, long time) {
            if (from + 1 < BELTS) {
                return belts.get(from + 1).enter(parcel, 0, over, time);
            }
            for (int k = 0; k < GRINDERS; k++) {
                Grinder g = grinders.get((nextParcel + k) % GRINDERS);
                if (g.input < STACK) {
                    g.input++;
                    nextParcel++;
                    return true;
                }
            }
            return false;
        }

        int onBelts() {
            return belts.stream().mapToInt(b -> b.parcels().size()).sum();
        }

        int produced() {
            return grinders.stream().mapToInt(g -> g.output).sum();
        }

        int total() {
            return ore + onBelts() + grinders.stream().mapToInt(g -> g.input + g.output).sum();
        }
    }

    private static final class Factory {
        final List<Line> lines = new ArrayList<>();
        ShaftGrid grid = new ShaftGrid(65_536);
        long time;

        Factory(int count, int coal, int ore) {
            for (int i = 0; i < count; i++) {
                lines.add(new Line(4 * i, coal, ore));
            }
            lines.forEach(l -> l.join(grid));
        }

        void run(int ticks) {
            for (int i = 0; i < ticks; i++) {
                time++;
                for (Line l : lines) {
                    l.tick(grid, time);
                }
                grid.advance(DT);
            }
        }

        /** O que acontece ao fechar e abrir o mundo: so o que e salvo sobrevive; a rede e refeita, parada. */
        void restart() {
            for (Line l : lines) {
                l.engine = new FuelEngine(new Machine(FuelEngineSpecs.MACHINE, l.engine.machine().status()), EngineSpec.STANDARD, l.engine.fuelState());
                for (Grinder g : l.grinders) {
                    g.machine = new ShaftMachine(ProcessKind.GRINDER.spec(), ProcessKind.GRINDER.ratedOmega(), g.machine.machine().status());
                }
            }
            grid = new ShaftGrid(65_536);
            lines.forEach(l -> l.join(grid));
        }

        int produced() {
            return lines.stream().mapToInt(Line::produced).sum();
        }
    }

    /** Do carvao ao po: produz no ritmo certo, sem criar nem perder minerio, e com menos trabalho do que o carvao permite. */
    @Test
    void aLineProducesAndBalances() {
        Factory f = new Factory(1, 40, 200);
        f.run(20 * TICKS_PER_MINUTE);
        Line l = f.lines.get(0);
        assertEquals(200, l.total());
        assertTrue(l.produced() > 50 && l.produced() <= 80, "" + l.produced()); // 31 s por lote a potencia nominal, dois moedores
        double work = l.grinders.stream().mapToDouble(g -> g.received).sum();
        assertTrue(work > l.produced() * Grinder.JOB.joules(), "o desgaste desperdica, nunca ajuda");
        assertTrue(work < EngineSpec.STANDARD.torque().efficiency() * l.burnt, work + " de " + l.burnt);
        assertEquals((l.coalAtStart - l.coal) * COAL, l.burnt + l.engine.fuelState().remainingJoules(), 1.0);
    }

    /** Fechar e abrir o mundo varias vezes nao perde lote, carvao nem minerio; so o tempo de acelerar de novo. */
    @Test
    void restartingTheWorldLosesNothing() {
        Factory steady = new Factory(3, 40, 200);
        Factory restarted = new Factory(3, 40, 200);
        for (int i = 0; i < 10; i++) {
            steady.run(TICKS_PER_MINUTE);
            restarted.run(TICKS_PER_MINUTE);
            restarted.restart();
        }
        for (Line l : restarted.lines) {
            assertEquals(200, l.total());
            assertEquals((l.coalAtStart - l.coal) * COAL, l.burnt + l.engine.fuelState().remainingJoules(), 1.0);
        }
        int lost = steady.produced() - restarted.produced();
        assertTrue(lost >= 0 && lost <= 0.2 * steady.produced(), restarted.produced() + " contra " + steady.produced());
    }

    /** Sem carvao tudo para; com carvao de novo, continua do ponto em que estava. */
    @Test
    void runningOutOfFuelPausesTheFactory() {
        Factory f = new Factory(1, 2, 200);
        f.run(30 * TICKS_PER_MINUTE);
        Line l = f.lines.get(0);
        assertEquals(0, l.coal);
        assertEquals(0.0, f.grid.state(l.enginePos()).omega(), 1e-6);
        int before = l.produced();
        f.run(5 * TICKS_PER_MINUTE);
        assertEquals(before, l.produced());
        l.coal += 20;
        f.run(5 * TICKS_PER_MINUTE);
        assertTrue(l.produced() > before);
        assertEquals(200, l.total());
    }

    /** Uma grande instalacao: 500 motores, 1000 maquinas e 3000 esteiras. */
    @Test
    void aHugeFactoryKeepsUp() {
        Factory f = new Factory(500, 40, 200);
        f.run(200); // aquece
        long start = System.nanoTime();
        int ticks = 3 * TICKS_PER_MINUTE;
        f.run(ticks);
        double perTick = (System.nanoTime() - start) / 1e6 / ticks;
        System.out.printf("fabrica de 4500 blocos: %.2f ms por tick%n", perTick);
        assertTrue(perTick < 50, "um tick do jogo dura 50 ms: " + perTick);
        int first = f.lines.get(0).produced();
        assertTrue(first > 0);
        for (Line l : f.lines) {
            assertEquals(200, l.total());
            assertEquals(first, l.produced()); // linhas iguais dao resultados iguais
            assertTrue(Double.isFinite(l.engine.machine().kelvin()));
        }
    }

    /** Tirar e por pedacos com tudo funcionando: a rede se divide e se junta sem travar. */
    @Test
    void buildingWhileRunning() {
        Factory f = new Factory(20, 40, 200);
        java.util.Random random = new java.util.Random(59);
        List<GridPos> removed = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            Line l = f.lines.get(random.nextInt(f.lines.size()));
            GridPos p = l.belt(1 + random.nextInt(BELTS - 1));
            if (f.grid.contains(p)) {
                f.grid.remove(p);
                removed.add(p);
            }
            if (removed.size() > 15) {
                f.grid.add(removed.remove(random.nextInt(removed.size())), TransportPhysics.node(null), SIDES);
            }
            f.run(3);
        }
        removed.forEach(p -> f.grid.add(p, TransportPhysics.node(null), SIDES));
        f.run(5 * TICKS_PER_MINUTE);
        for (Line l : f.lines) {
            assertEquals(200, l.total());
            assertTrue(f.grid.state(l.grinders.get(0).pos).omega() > 0.0);
        }
    }
}
