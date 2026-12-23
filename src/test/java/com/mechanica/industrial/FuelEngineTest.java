package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.engine.*;
import com.mechanica.industrial.machine.*;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.combustion.*;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FuelEngineTest {
    private static final double DT = 0.05;
    private static final MachineEnvironment ROOM = MachineEnvironment.simple(293, 1);
    private static final GridPos ENGINE = new GridPos(0, 0, 0);
    private static final double COAL = 4e6;

    private static final class Bunker implements FuelSupply {
        int items;
        FuelKind kind = FuelKind.COAL;

        Bunker(int items) {
            this.items = items;
        }

        @Override
        public Optional<FuelSpec> peek() {
            return items > 0 ? Optional.of(new FuelSpec(kind, COAL)) : Optional.empty();
        }

        @Override
        public void take() {
            items--;
        }
    }

    /** Motor, dois eixos e uma carga, em linha para o leste. */
    private static final class Line {
        final ShaftGrid grid = new ShaftGrid(100);
        final FuelEngine engine = new FuelEngine(new Machine(FuelEngineSpecs.MACHINE, MachineStatus.fresh(293)), EngineSpec.STANDARD, FireboxState.EMPTY);
        final Bunker fuel;
        final GridPos load = new GridPos(3, 0, 0);
        double input;
        double burnt;
        double work;
        FuelEngine.Step last;

        Line(int items, LoadProfile profile) {
            fuel = new Bunker(items);
            NodeSpec shaft = NodeSpec.passive().withInertia(2).withFriction(new Friction(1, 0.02));
            // ordem de colocacao nao importa
            grid.add(load, NodeSpec.load(profile).withInertia(5), Set.of(Face.WEST));
            grid.add(new GridPos(1, 0, 0), shaft, EnumSet.of(Face.EAST, Face.WEST));
            grid.add(ENGINE, NodeSpec.source(EngineSpec.STANDARD.torque(), 0, 1).withInertia(20), Set.of(Face.EAST));
            grid.add(new GridPos(2, 0, 0), shaft, EnumSet.of(Face.EAST, Face.WEST));
        }

        void run(double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                last = engine.tick(ROOM, fuel, grid.state(ENGINE), DT);
                if (last.inputWatts() != input) {
                    input = last.inputWatts();
                    grid.setInputPower(ENGINE, input);
                }
                burnt += last.fuelJoules();
                grid.advance(DT);
                work -= grid.state(load).powerWatts() * DT;
            }
        }
    }

    @Test
    void burnsCoalTurnsTheShaftAndConservesEnergy() {
        Line l = new Line(5, new LoadProfile(300, 10, 0));
        l.run(60);
        assertEquals(MachineState.OPERATING, l.last.state());
        double omega = l.grid.state(l.load).omega();
        assertTrue(omega > 10 && omega < 30, "" + omega);
        assertEquals(omega, l.grid.state(ENGINE).omega(), 1e-9);
        l.run(3000);
        assertEquals(0, l.fuel.items);
        assertEquals(5 * COAL, l.burnt, 1);
        assertEquals(MachineIssue.Kind.NO_FUEL, l.last.issue().kind());
        assertTrue(l.work < 0.3 * l.burnt && l.work > 0.25 * l.burnt, l.work + " / " + l.burnt);
        assertEquals(0, l.grid.state(l.load).omega(), 1e-6);
    }

    @Test
    void idlingUsesLittleFuelAndOverloadIsReported() {
        Line idle = new Line(10, new LoadProfile(0, 0, 0));
        idle.run(300);
        assertTrue(idle.burnt < 0.1 * 50_000 * 300, "" + idle.burnt);
        Line heavy = new Line(10, new LoadProfile(1300, 0, 0));
        heavy.run(20);
        assertEquals(MachineState.OVERLOADED, heavy.last.state());
        Line stuck = new Line(10, new LoadProfile(5000, 0, 0));
        stuck.run(5);
        assertEquals(0, stuck.grid.state(ENGINE).omega(), 0);
        assertEquals(MachineState.OVERLOADED, stuck.last.state());
    }

    @Test
    void lavaDoesNotRunItAndSwitchStopsIt() {
        Line l = new Line(5, new LoadProfile(100, 0, 0));
        l.fuel.kind = FuelKind.LAVA;
        l.run(1);
        assertEquals(5, l.fuel.items);
        assertEquals(MachineState.IDLE, l.last.state());
        l.fuel.kind = FuelKind.COAL;
        l.run(5);
        l.engine.machine().setOn(false);
        l.run(60);
        assertEquals(MachineState.OFF, l.last.state());
        assertEquals(0, l.grid.state(ENGINE).omega(), 1e-6);
        FireboxState saved = l.engine.fuelState();
        assertEquals(FuelKind.COAL, saved.kind());
        assertEquals(COAL - l.burnt, saved.remainingJoules(), 1e-3);
    }

    @Test
    void staysCoolAtRatedLoadForHours() {
        Line l = new Line(100_000, new LoadProfile(1000, 0, 0));
        l.run(4 * 3600);
        assertTrue(l.last.issue() == null, "" + l.last);
        assertTrue(l.engine.machine().kelvin() > 350 && l.engine.machine().kelvin() < 480, "" + l.engine.machine().kelvin());
        assertTrue(l.engine.machine().wear().wear() > 0.05 && l.engine.machine().wear().wear() < 0.5, "" + l.engine.machine().wear());
    }

    // ---------- grade ----------

    @Test
    void onlyFacingEndsConnectAndRemovalSplits() {
        ShaftGrid g = new ShaftGrid(10);
        NodeSpec s = NodeSpec.passive().withInertia(1).withFriction(new Friction(0, 0.1));
        g.add(ENGINE, NodeSpec.source(EngineSpec.STANDARD.torque(), 50_000, 1).withInertia(20), Set.of(Face.EAST));
        g.add(new GridPos(1, 0, 0), s, EnumSet.of(Face.EAST, Face.WEST));
        g.add(new GridPos(1, 1, 0), s, EnumSet.of(Face.EAST, Face.WEST)); // ao lado, paralelo
        g.add(new GridPos(-1, 0, 0), s, EnumSet.of(Face.EAST, Face.WEST)); // atras do motor, sem ponta
        g.add(new GridPos(2, 0, 0), s, EnumSet.of(Face.UP, Face.DOWN)); // atravessado
        g.advance(1);
        assertTrue(g.state(new GridPos(1, 0, 0)).omega() > 1);
        assertEquals(0, g.state(new GridPos(1, 1, 0)).omega(), 0);
        assertEquals(0, g.state(new GridPos(-1, 0, 0)).omega(), 0);
        assertEquals(0, g.state(new GridPos(2, 0, 0)).omega(), 0);
        g.add(new GridPos(2, 0, 0), s, EnumSet.of(Face.EAST, Face.WEST)); // girou o bloco
        g.advance(5);
        assertEquals(g.state(ENGINE).omega(), g.state(new GridPos(2, 0, 0)).omega(), 1e-9);
        g.remove(new GridPos(1, 0, 0));
        assertEquals(0, g.state(new GridPos(1, 0, 0)).omega(), 0);
        for (int i = 0; i < 3000; i++) {
            g.advance(DT);
        }
        assertTrue(g.state(new GridPos(2, 0, 0)).omega() < 0.01);
        assertTrue(g.state(ENGINE).omega() > 20);
        assertEquals(4, g.size());
    }

    @Test
    void limitIsRespected() {
        ShaftGrid g = new ShaftGrid(2);
        assertTrue(g.add(new GridPos(0, 0, 0), NodeSpec.passive(), Set.of()));
        assertTrue(g.add(new GridPos(1, 0, 0), NodeSpec.passive(), Set.of()));
        assertFalse(g.add(new GridPos(2, 0, 0), NodeSpec.passive(), Set.of()));
        assertTrue(g.add(new GridPos(1, 0, 0), NodeSpec.passive(), Set.of())); // troca no mesmo lugar
        assertThrows(IllegalArgumentException.class, () -> g.setInputPower(new GridPos(9, 9, 9), 1));
        assertEquals(0, g.state(new GridPos(9, 9, 9)).omega(), 0);
    }
}
