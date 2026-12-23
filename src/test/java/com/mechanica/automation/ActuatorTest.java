package com.mechanica.automation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.network.Face;
import com.mechanica.automation.actuator.*;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.electrical.*;
import com.mechanica.fluid.*;
import com.mechanica.industrial.engine.*;
import com.mechanica.industrial.machine.*;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.combustion.*;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ActuatorTest {
    private static final double DT = 0.05;
    private static final GridPos ENGINE = new GridPos(0, 0, 0);
    private static final GridPos DEVICE = new GridPos(1, 0, 0);
    private static final GridPos LOAD = new GridPos(2, 0, 0);
    private static final Set<Face> LINE = EnumSet.of(Face.WEST, Face.EAST);

    /** Motor de verdade, um bloco de controle e uma carga, em linha. */
    private static final class Line implements IControllable, FuelSupply {
        final ShaftGrid grid = new ShaftGrid(10);
        final FuelEngine engine = new FuelEngine(new Machine(FuelEngineSpecs.MACHINE, MachineStatus.fresh(293)), EngineSpec.STANDARD, FireboxState.EMPTY);
        MachineDrive drive;
        double input;
        double burnt;
        int commands;

        Line(LoadProfile load, Transmission t) {
            grid.add(ENGINE, NodeSpec.source(EngineSpec.STANDARD.torque(), 0, 1).withInertia(20).withFriction(new Friction(5, 0.1)), Set.of(Face.EAST));
            grid.add(DEVICE, NodeSpec.passive().withInertia(4).withFriction(new Friction(2, 0.04)), LINE, Map.of(Face.EAST, t));
            grid.add(LOAD, NodeSpec.load(load).withInertia(20), Set.of(Face.WEST));
        }

        void run(double seconds) {
            for (int i = 0; i < seconds / DT; i++) {
                if (drive != null) {
                    drive.tick(this, rpm(ENGINE), DT);
                }
                FuelEngine.Step s = engine.tick(MachineEnvironment.simple(293, 1), this, grid.state(ENGINE), DT);
                if (s.inputWatts() != input) {
                    input = s.inputWatts();
                    grid.setInputPower(ENGINE, input);
                }
                burnt += s.fuelJoules();
                grid.advance(DT);
            }
        }

        double rpm(GridPos p) {
            return Rotation.radPerSecondToRpm(Math.abs(grid.state(p).omega()));
        }

        @Override
        public Optional<FuelSpec> peek() {
            return Optional.of(new FuelSpec(FuelKind.COAL, 4e6));
        }

        @Override
        public void take() {}

        @Override
        public boolean isOn() {
            return engine.machine().isOn();
        }

        @Override
        public void switchOn(boolean on) {
            engine.machine().setOn(on);
        }

        @Override
        public boolean canThrottle() {
            return true;
        }

        @Override
        public double throttle() {
            return engine.machine().throttle();
        }

        @Override
        public void setThrottle(double f) {
            commands++;
            engine.machine().setThrottle(f);
        }
    }

    @Test
    void positionerTakesTimeAndStopsAtTheTarget() {
        Positioner p = new Positioner(0, 2);
        assertEquals(1.0, p.moveTo(7), 0.0);
        for (int i = 0; i < 20; i++) {
            assertTrue(p.advance(DT));
        }
        assertEquals(0.5, p.position(), 1e-9);
        p.moveTo(0.52);
        p.advance(DT);
        assertEquals(0.52, p.position(), 0.0);
        assertFalse(p.advance(DT));
        assertThrows(IllegalArgumentException.class, () -> p.moveTo(Double.NaN));
    }

    @Test
    void clutchIsolatesTheLoadAndEngagesAgain() {
        Line l = new Line(new LoadProfile(100, 5, 0), Transmission.RELEASED);
        l.run(60);
        assertTrue(l.rpm(ENGINE) > 200);
        assertEquals(0.0, l.rpm(LOAD), 0.0);
        double before = l.grid.state(ENGINE).omega();
        l.grid.setTransmission(DEVICE, Face.EAST, Transmission.DIRECT);
        l.grid.advance(0);
        double after = l.grid.state(LOAD).omega();
        assertEquals(24 * before / 44, after, 1e-6); // momento angular conservado: a carga pega embalo e o motor perde
        assertEquals(after, l.grid.state(ENGINE).omega(), 1e-9);
        l.run(60);
        assertTrue(l.rpm(LOAD) > 150);
        l.grid.setTransmission(DEVICE, Face.EAST, Transmission.RELEASED);
        l.run(60);
        assertEquals(0.0, l.rpm(LOAD), 0.0);
        assertTrue(l.rpm(ENGINE) > 200);
    }

    @Test
    void clutchStaysReleasedWhenTheNeighborIsReplaced() {
        Line l = new Line(new LoadProfile(100, 5, 0), Transmission.RELEASED);
        l.grid.add(LOAD, NodeSpec.load(new LoadProfile(100, 5, 0)).withInertia(20), Set.of(Face.WEST));
        l.run(30);
        assertEquals(0.0, l.rpm(LOAD), 0.0);
        assertThrows(IllegalArgumentException.class, () -> l.grid.setTransmission(LOAD, Face.EAST, Transmission.DIRECT));
    }

    @Test
    void everyGearKeepsRatioAndEnergy() {
        assertEquals(1.0, SpeedRatio.ratio(SpeedRatio.DIRECT_GEAR), 0.0);
        assertEquals(0.25, SpeedRatio.ratio(0), 0.0);
        for (int gear = 0; gear <= SpeedRatio.LAST_GEAR; gear++) {
            assertEquals(gear, SpeedRatio.gear(SpeedRatio.position(gear)));
            Line l = new Line(new LoadProfile(50, 2, 0), SpeedRatio.transmission(SpeedRatio.position(gear)));
            l.run(120);
            assertEquals(SpeedRatio.ratio(gear), l.rpm(LOAD) / l.rpm(ENGINE), 1e-9);
            double in = l.grid.state(ENGINE).powerWatts() + l.grid.state(DEVICE).powerWatts();
            double out = -l.grid.state(LOAD).powerWatts();
            assertEquals(0.95 * in, out, 0.01 * in);
        }
    }

    @Test
    void changingGearNeverCreatesEnergy() {
        Line l = new Line(new LoadProfile(0, 0, 0), SpeedRatio.transmission(0));
        l.run(60);
        l.switchOn(false);
        l.run(DT);
        double energy = energy(l);
        for (int gear = 0; gear < 60; gear++) {
            l.grid.setTransmission(DEVICE, Face.EAST, SpeedRatio.transmission(SpeedRatio.position(gear * 7 % 16)));
            l.grid.advance(0);
            assertTrue(energy(l) <= energy * (1 + 1e-9));
            energy = energy(l);
        }
    }

    private static double energy(Line l) {
        return 0.5 * (20 * sq(l.grid.state(ENGINE).omega()) + 4 * sq(l.grid.state(DEVICE).omega()) + 20 * sq(l.grid.state(LOAD).omega()));
    }

    private static double sq(double v) {
        return v * v;
    }

    @Test
    void governorHoldsTheSpeedWhenTheLoadChanges() {
        Line l = new Line(new LoadProfile(50, 2, 0), Transmission.DIRECT);
        l.drive = new MachineDrive();
        l.drive.nextMode(l);
        l.drive.nextMode(l);
        assertEquals(MachineDrive.Mode.GOVERNOR, l.drive.mode());
        l.drive.setSetpoint(150);
        l.run(90);
        assertEquals(150, l.rpm(ENGINE), 3);
        double light = l.throttle();
        l.grid.setLoad(LOAD, new LoadProfile(400, 5, 0));
        l.run(90);
        assertEquals(150, l.rpm(ENGINE), 3);
        assertTrue(l.throttle() > light + 0.1);
        int settled = l.commands;
        l.run(60);
        assertTrue(l.commands - settled < 10, "regulador inquieto: " + (l.commands - settled));
        l.grid.setLoad(LOAD, null); // carga some de repente
        double peak = 0;
        for (int i = 0; i < 600; i++) {
            l.run(DT);
            peak = Math.max(peak, l.rpm(ENGINE));
        }
        assertTrue(peak < 190, "pico " + peak);
        l.run(60);
        assertEquals(150, l.rpm(ENGINE), 5);
    }

    @Test
    void governorSavesFuel() {
        Line free = new Line(new LoadProfile(50, 2, 0), Transmission.DIRECT);
        Line held = new Line(new LoadProfile(50, 2, 0), Transmission.DIRECT);
        held.drive = new MachineDrive();
        held.drive.nextMode(held);
        held.drive.nextMode(held);
        held.drive.setSetpoint(120);
        free.run(300);
        held.run(300);
        assertTrue(held.burnt < 0.7 * free.burnt, held.burnt + " / " + free.burnt);
    }

    @Test
    void switchActsOnceAndLeavesTheHandFree() {
        Line l = new Line(new LoadProfile(50, 2, 0), Transmission.DIRECT);
        l.drive = new MachineDrive();
        l.run(1);
        assertTrue(l.isOn()); // sem comando nao mexe em nada
        l.drive.command(0);
        l.run(1);
        assertFalse(l.isOn());
        l.switchOn(true);
        l.run(1);
        assertTrue(l.isOn());
        l.drive.nextMode(l);
        l.drive.command(6);
        l.run(1);
        assertEquals(0.4, l.throttle(), 1e-9);
        l.drive.release(l);
        assertEquals(1.0, l.throttle(), 0.0);
    }

    @Test
    void driveSettingsSurviveSaving() throws DataCorruptionException {
        MachineDrive d = MachineDrive.fromStored("GOVERNOR", 200);
        assertEquals(200, d.setpoint(), 0.0);
        assertEquals(600, d.setSetpoint(9999), 0.0);
        assertTrue(Double.isNaN(MachineDrive.fromStored("SWITCH", Double.NaN).setpoint()));
        assertThrows(DataCorruptionException.class, () -> MachineDrive.fromStored("THROTTLE", 2));
        assertThrows(DataCorruptionException.class, () -> MachineDrive.fromStored("TURBO", 1));
        assertThrows(IllegalArgumentException.class, () -> d.setSetpoint(Double.NaN));
    }

    @Test
    void valveControlsTheFlowOfTheFluidNetwork() {
        FluidNetwork n = new FluidNetwork(4);
        FluidProperties water = new FluidProperties(FluidPhase.LIQUID, 1000, 0, 1e-3, 4186, 273.15, 373.15);
        int high = n.addTank(water, TankSpec.open(20, 4, 1e6), 5, new FluidContents(15_000, 300));
        int low = n.addTank(water, TankSpec.open(20, 4, 1e6), 0, new FluidContents(0, 300));
        int pipe = n.connect(high, low, PipeSpec.plain(5, 0.1, 1e-4, 1e6));
        NetworkActuator valve = new NetworkActuator(new Positioner(0, 2), v -> n.setOpening(pipe, v));
        n.advance(DT);
        assertEquals(0.0, n.pipeState(pipe).massFlowKgPerS(), 0.0);
        valve.setSetpoint(1);
        double last = 0;
        for (int i = 0; i < 40; i++) {
            valve.advance(DT);
            n.advance(DT);
            assertTrue(n.pipeState(pipe).massFlowKgPerS() >= last - 0.5);
            last = n.pipeState(pipe).massFlowKgPerS();
        }
        assertEquals(1.0, valve.position(), 1e-9);
        assertTrue(last > 10);
        valve.setSetpoint(0);
        for (int i = 0; i < 41; i++) {
            valve.advance(DT);
        }
        n.advance(DT);
        assertEquals(0.0, n.pipeState(pipe).massFlowKgPerS(), 0.0);
    }

    @Test
    void electricalSwitchCutsTheCurrent() {
        ElectricalNetwork net = new ElectricalNetwork(4);
        int source = net.addNode(ElectricalNodeSpec.source(new SourceModel(240, 0.1)));
        int lamp = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(23.9)));
        net.connect(source, lamp, new CableSpec(1.0e-6, 1000));
        NetworkActuator s = new NetworkActuator(new Positioner(1, DT), v -> net.setClosed(source, lamp, v >= 0.5));
        net.solve();
        assertTrue(net.state(lamp).loadCurrentAmperes() > 9);
        s.setSetpoint(0);
        s.advance(DT);
        net.solve();
        assertEquals(0.0, net.state(lamp).loadCurrentAmperes(), 0.0);
    }
}
