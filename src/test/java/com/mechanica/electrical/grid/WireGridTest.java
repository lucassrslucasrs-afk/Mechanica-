package com.mechanica.electrical.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.generator.Dynamo;
import com.mechanica.electrical.motor.ElectricMotor;
import com.mechanica.electrical.protection.CircuitBreaker;
import com.mechanica.electrical.protection.Fuse;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.electrical.storage.MainsBattery;
import com.mechanica.electrical.transformer.TransformerSpec;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WireGridTest {
    private static final double TICK = 0.05;
    private static final double AMBIENT = 293.15;
    private static final Set<Face> ALL = EnumSet.allOf(Face.class);
    private static final Set<Face> ROW = Set.of(Face.WEST, Face.EAST);

    private final WireGrid grid = new WireGrid(2000);

    private static GridPos at(int x, int y) {
        return new GridPos(x, y, 0);
    }

    private void cables(int from, int to, int y) {
        for (int x = from; x <= to; x++) {
            grid.add(at(x, y), WirePart.cable(ROW));
        }
    }

    private void source(GridPos pos, double volts) {
        grid.add(pos, WirePart.terminal(ALL));
        grid.setSource(pos, new SourceModel(volts, 0.01));
    }

    private void load(GridPos pos, ElectricalLoad load) {
        grid.add(pos, WirePart.terminal(ALL));
        grid.setLoad(pos, load);
    }

    /** Bateria: so cabo, e so nos terminais. */
    @Test
    void clampOnlyTakesACable() {
        source(at(0, 0), 120);
        grid.add(at(1, 0), WirePart.clamp(Face.WEST));
        grid.advance(TICK);
        assertEquals(0.0, grid.volts(at(1, 0)), "encostada no gerador");
        grid.remove(at(1, 0));
        cables(1, 1, 0);
        grid.add(at(2, 0), WirePart.clamp(Face.UP));
        grid.advance(TICK);
        assertEquals(0.0, grid.volts(at(2, 0)), "cabo num lado sem terminais");
        grid.remove(at(2, 0));
        grid.add(at(2, 0), WirePart.clamp(Face.WEST));
        grid.advance(TICK);
        assertEquals(120.0, grid.volts(at(2, 0)), 1.0e-6);
    }

    /** Uma peca posta ou tirada em outro canto do mundo nao pisca as luzes daqui. */
    @Test
    void workElsewhereDoesNotBlinkTheLamps() {
        source(at(0, 0), 120);
        cables(1, 3, 0);
        load(at(4, 0), ElectricalLoad.resistive(144.0));
        grid.advance(TICK);
        double volts = grid.volts(at(4, 0));
        double amperes = grid.amperes(at(2, 0));
        double watts = grid.loadWatts(at(4, 0));
        assertTrue(volts > 119.0 && amperes > 0.8 && watts > 98.0, volts + " V, " + amperes + " A, " + watts + " W");
        for (Runnable work : List.<Runnable>of(() -> grid.add(at(50, 9), WirePart.cable(ROW)), () -> grid.remove(at(50, 9)))) {
            work.run();
            assertEquals(volts, grid.volts(at(4, 0)));
            assertEquals(amperes, grid.amperes(at(2, 0)));
            assertEquals(watts, grid.loadWatts(at(4, 0)));
            assertEquals(0.0, grid.volts(at(50, 9)), "a peca nova ainda nao tem conta");
            grid.advance(TICK);
            assertEquals(volts, grid.volts(at(4, 0)), 1.0e-9);
        }
    }

    /** Dez cabos valem um so dez vezes mais comprido. */
    @Test
    void rowOfCablesIsOneLongCable() {
        source(at(0, 0), 120);
        cables(1, 10, 0);
        load(at(11, 0), ElectricalLoad.resistive(2.0));
        grid.advance(TICK);
        double amperes = 120.0 / (0.01 + 0.031 + 2.0);
        assertEquals(amperes, grid.amperes(at(5, 0)), 1.0e-6);
        assertEquals(2.0 * amperes, grid.volts(at(11, 0)), 1.0e-6);
        grid.remove(at(5, 0));
        grid.advance(TICK);
        assertEquals(0.0, grid.volts(at(11, 0)));
        assertEquals(120.0, grid.volts(at(1, 0)), 1.0e-6);
    }

    /** Dois caminhos entre os mesmos pontos dividem a corrente. */
    @Test
    void parallelPathsShareTheCurrent() {
        source(at(0, 0), 120);
        grid.add(at(1, 0), WirePart.cable(Set.of(Face.WEST, Face.EAST, Face.UP)));
        grid.add(at(1, 1), WirePart.cable(Set.of(Face.DOWN, Face.EAST)));
        grid.add(at(2, 1), WirePart.cable(ROW));
        grid.add(at(3, 1), WirePart.cable(Set.of(Face.WEST, Face.DOWN)));
        grid.add(at(2, 0), WirePart.cable(ROW));
        grid.add(at(3, 0), WirePart.cable(Set.of(Face.WEST, Face.EAST, Face.UP)));
        load(at(4, 0), ElectricalLoad.resistive(1.0));
        grid.advance(TICK);
        double total = grid.amperes(at(4, 0));
        assertTrue(total > 100.0);
        assertEquals(total, grid.amperes(at(2, 0)) + grid.amperes(at(2, 1)), 1.0e-6);
        assertTrue(grid.amperes(at(2, 0)) > grid.amperes(at(2, 1)));
    }

    private double[] leaving(GridPos pos) {
        return grid.leaving(pos);
    }

    /** Em cada cabo, o que entra sai; e sai para o lado da carga, tambem com dois caminhos. */
    @Test
    void flowPointsFromSourceToLoad() {
        source(at(0, 0), 120);
        grid.add(at(1, 0), WirePart.cable(Set.of(Face.WEST, Face.EAST, Face.UP)));
        grid.add(at(1, 1), WirePart.cable(Set.of(Face.DOWN, Face.EAST)));
        grid.add(at(2, 1), WirePart.cable(ROW));
        grid.add(at(3, 1), WirePart.cable(Set.of(Face.WEST, Face.DOWN)));
        grid.add(at(2, 0), WirePart.cable(ROW));
        grid.add(at(3, 0), WirePart.cable(Set.of(Face.WEST, Face.EAST, Face.UP)));
        load(at(4, 0), ElectricalLoad.resistive(1.0));
        grid.advance(TICK);
        double total = grid.amperes(at(4, 0));
        assertEquals(-total, leaving(at(1, 0))[Face.WEST.ordinal()], 1.0e-6);
        assertEquals(total, leaving(at(3, 0))[Face.EAST.ordinal()], 1.0e-6);
        assertTrue(leaving(at(2, 1))[Face.EAST.ordinal()] > 0.0);
        assertTrue(leaving(at(3, 1))[Face.DOWN.ordinal()] > 0.0);
        assertTrue(leaving(at(1, 1))[Face.DOWN.ordinal()] < 0.0);
        for (GridPos p : List.of(at(1, 0), at(2, 0), at(3, 0), at(1, 1), at(2, 1), at(3, 1))) {
            assertEquals(0.0, java.util.Arrays.stream(leaving(p)).sum(), 1.0e-6, p.toString());
        }
        List<GridPos> told = new java.util.ArrayList<>();
        grid.changedFlows((p, flow) -> told.add(p));
        assertEquals(6, told.size());
        grid.changedFlows((p, flow) -> told.add(p));
        assertEquals(6, told.size(), "nada mudou: ninguem e avisado de novo");
        grid.remove(at(4, 0));
        grid.advance(TICK);
        assertEquals(0.0, leaving(at(3, 0))[Face.EAST.ordinal()]);
        grid.changedFlows((p, flow) -> assertEquals(CableFlow.NONE, flow));
    }

    @Test
    void flowCodeKeepsSideDirectionAndLevel() {
        double[] amperes = {0.0, 0.8, -20.0, 70.0, -200.0, 0.01};
        int flow = CableFlow.encode(amperes, CableFlow.NONE);
        int[] levels = {0, 1, 2, 3, CableFlow.OVERLOAD, 0};
        for (Face f : Face.values()) {
            assertEquals(levels[f.ordinal()], CableFlow.level(flow, f), f.name());
            assertEquals(amperes[f.ordinal()] >= 0.05, CableFlow.outward(flow, f), f.name());
        }
        double[] less = {0.0, 0.8, -14.0, 70.0, -200.0, 0.01};
        assertEquals(flow, CableFlow.encode(less, flow), "perto do limite, a faixa nao muda");
        less[2] = -10.0;
        assertEquals(1, CableFlow.level(CableFlow.encode(less, flow), Face.NORTH));
    }

    /** O motivo de existir o transformador: a mesma potencia, muito mais longe. */
    @Test
    void highVoltageLosesFarLess() {
        double direct = delivered(false);
        double raised = delivered(true);
        assertTrue(direct < 0.85, "" + direct);
        assertTrue(raised > 0.9, "" + raised);
    }

    private double delivered(boolean raise) {
        WireGrid g = new WireGrid(2000);
        g.add(at(0, 0), WirePart.terminal(ALL));
        g.setSource(at(0, 0), new SourceModel(130, 0.01));
        int length = 100;
        for (int x = 1; x <= length; x++) {
            g.add(at(x, 0), WirePart.cable(ROW));
        }
        if (raise) {
            g.add(at(1, 0), WirePart.transformer(Face.EAST, new TransformerSpec(4.0, 25_000, 0.98, 0.004, 1.5)));
            g.add(at(length, 0), WirePart.transformer(Face.EAST, new TransformerSpec(0.25, 25_000, 0.98, 0.004, 1.5)));
        }
        g.add(at(length + 1, 0), WirePart.terminal(ALL));
        g.setLoad(at(length + 1, 0), ElectricalLoad.constantPower(10_000));
        for (int i = 0; i < 40; i++) {
            g.advance(TICK);
        }
        return g.loadWatts(at(length + 1, 0)) / (130.0 * g.amperes(at(0, 0)));
    }

    /** Rede alta que desaba nao pode passar por rede comum. */
    @Test
    void transformerLetsGoOfAWeakNetwork() {
        source(at(0, 0), 120);
        grid.add(at(1, 0), WirePart.transformer(Face.EAST, new TransformerSpec(4.0, 25_000, 0.98, 0.004, 1.5)));
        load(at(2, 0), ElectricalLoad.resistive(100.0));
        double[] supply = {120, 90, 70, 90, 120};
        boolean[] works = {true, true, false, false, true};
        for (int i = 0; i < supply.length; i++) {
            source(at(0, 0), supply[i]);
            for (int t = 0; t < 10; t++) {
                grid.advance(TICK);
            }
            assertEquals(works[i], grid.outputVolts(at(1, 0)) > 300.0, supply[i] + " V: " + grid.outputVolts(at(1, 0)));
        }
        assertTrue(MainsVoltage.usable(MainsVoltage.onCommonScale(grid.volts(at(2, 0)))));
        assertEquals(120.0, MainsVoltage.onCommonScale(120.0));
    }

    @Test
    void breakerOpensAndClosesAgainFuseMustBeReplaced() {
        source(at(0, 0), 120);
        grid.add(at(1, 0), WirePart.gate(Face.EAST, new CircuitBreaker(100, 50_000, 10, 5)));
        load(at(2, 0), ElectricalLoad.resistive(0.6));
        int ticks = 0;
        while (!grid.tripped(at(1, 0)) && ticks++ < 1000) {
            assertEquals(List.of(), grid.advance(TICK));
        }
        assertTrue(ticks > 20 && ticks < 100, "" + ticks);
        assertEquals(0.0, grid.volts(at(2, 0)));
        grid.setLoad(at(2, 0), ElectricalLoad.resistive(2.0));
        grid.setClosed(at(1, 0), true);
        grid.advance(TICK);
        assertTrue(grid.volts(at(2, 0)) > 110);
        grid.setLoad(at(2, 0), ElectricalLoad.resistive(0.05)); // quase um curto: abre na hora
        grid.advance(TICK);
        assertTrue(grid.tripped(at(1, 0)));
        grid.add(at(1, 0), WirePart.gate(Face.EAST, new Fuse(60, 15_000, 5)));
        grid.setClosed(at(1, 0), true);
        grid.advance(TICK);
        assertTrue(grid.tripped(at(1, 0)));
    }

    /** Sem protecao, o cabo sobrecarregado derrete; com folga, dura para sempre. */
    @Test
    void overloadedCableMelts() {
        source(at(0, 0), 120);
        cables(1, 5, 0);
        load(at(6, 0), ElectricalLoad.resistive(0.9));
        for (int i = 0; i < 20 * 120; i++) {
            assertEquals(List.of(), grid.advance(TICK));
        }
        grid.setLoad(at(6, 0), ElectricalLoad.resistive(0.5));
        List<GridPos> melted = List.of();
        int ticks = 0;
        while (melted.isEmpty() && ticks++ < 1000) {
            melted = grid.advance(TICK);
        }
        assertEquals(List.of(at(3, 0)), melted);
        assertTrue(ticks > 40, "" + ticks);
    }

    // ---------- com maquinas ----------

    /** Motor a carvao, gerador, dez cabos e motor eletrico: a energia so diminui no caminho. */
    @Test
    void engineToMotorThroughWires() {
        MechanicalNetwork shafts = new MechanicalNetwork(4);
        int engine = shafts.addNode(NodeSpec.source(EngineSpec.STANDARD.torque(), 50_000, 1).withInertia(20));
        int far = shafts.addNode(NodeSpec.source(ElectricMotor.TORQUE, 0, 1).withInertia(20).withLoad(new LoadProfile(250, 0, 0)));
        GridPos a = at(0, 0);
        GridPos b = at(11, 0);
        grid.add(a, WirePart.terminal(ALL));
        cables(1, 10, 0);
        grid.add(b, WirePart.terminal(ALL));
        Dynamo dynamo = new Dynamo();
        ElectricMotor motor = new ElectricMotor();
        for (int i = 0; i < 20 * 120; i++) {
            double omega = shafts.lastState(engine).omega();
            dynamo.update(omega, grid.volts(a), grid.amperes(a));
            grid.setSource(a, dynamo.source());
            shafts.setLoad(engine, dynamo.load(omega, grid.amperes(a)));
            motor.update(true, shafts.lastState(far).omega(), grid.volts(b));
            grid.setLoad(b, motor.demand() > 0 ? ElectricalLoad.constantPower(motor.demand()) : null);
            shafts.setInputPower(far, ElectricMotor.useful(grid.loadWatts(b)));
            shafts.advance(TICK);
            assertEquals(List.of(), grid.advance(TICK));
        }
        double omega = shafts.lastState(far).omega();
        double useful = 250 * omega;
        double spent = dynamo.load(shafts.lastState(engine).omega(), grid.amperes(a)).requiredTorque(shafts.lastState(engine).omega()) * shafts.lastState(engine).omega();
        assertTrue(omega > 20, "motor a " + omega);
        assertTrue(MainsVoltage.usable(grid.volts(b)), "" + grid.volts(b));
        assertTrue(useful < 0.9 * spent && useful > 0.6 * spent, useful + " de " + spent);
    }

    @Test
    void batteryChargesThenCarriesTheLoadAlone() {
        GridPos cell = at(1, 0);
        source(at(0, 0), 126);
        grid.add(cell, WirePart.terminal(ALL));
        load(at(2, 0), ElectricalLoad.constantPower(1000));
        MainsBattery battery = new MainsBattery(BatteryTier.BASIC, BatteryState.fresh(0, AMBIENT));
        double peak = 0;
        for (int i = 0; i < 20 * 1200; i++) {
            battery.update(grid.volts(cell), grid.amperes(cell), AMBIENT, TICK);
            grid.setSource(cell, battery.source());
            grid.advance(TICK);
            peak = Math.max(peak, i > 20 ? -battery.watts() : 0);
        }
        assertTrue(battery.charge() > 0.7, "" + battery.charge());
        assertTrue(peak < 1.05 * battery.spec().maxChargePowerWatts(), "" + peak);
        double full = battery.state().storedJoules();
        grid.setSource(at(0, 0), null);
        double given = 0;
        int seconds = 0;
        for (; battery.state().storedJoules() > 0 && seconds < 3000; seconds++) {
            for (int i = 0; i < 20; i++) {
                battery.update(grid.volts(cell), grid.amperes(cell), AMBIENT, TICK);
                grid.setSource(cell, battery.source());
                grid.advance(TICK);
                given += grid.loadWatts(at(2, 0)) * TICK;
            }
        }
        assertTrue(given < full && given > 0.7 * full, given + " de " + full);
    }

    /** O gerador parado nao puxa corrente da bateria. */
    @Test
    void stoppedGeneratorDoesNotDrainTheGrid() {
        Dynamo dynamo = new Dynamo();
        dynamo.update(27, 0, 0);
        assertNotNull(dynamo.source());
        dynamo.update(20, 118, -5);
        assertNull(dynamo.source());
        dynamo.update(20, 118, 0);
        assertNull(dynamo.source());
        dynamo.update(0, 0, 0);
        assertNull(dynamo.source());
    }
}
