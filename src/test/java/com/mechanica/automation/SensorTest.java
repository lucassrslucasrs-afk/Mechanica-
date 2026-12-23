package com.mechanica.automation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.*;
import com.mechanica.automation.sensor.SensorSettings.Mode;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.electrical.*;
import com.mechanica.fluid.PipeState;
import com.mechanica.fluid.TankState;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SensorTest {
    private static SensorSettings with(Quantity q, Mode m, double reference) {
        return new SensorSettings(q, m, reference);
    }

    @Test
    void proportionalSignalCoversTheWholeRange() {
        SensorSettings s = with(Quantity.ROTATION_SPEED, Mode.PROPORTIONAL, 300);
        assertEquals(0, s.signal(0, 0));
        assertEquals(1, s.signal(0.5, 0));
        assertEquals(7, s.signal(150, 0));
        assertEquals(14, s.signal(299, 0));
        assertEquals(15, s.signal(300, 0));
        assertEquals(15, s.signal(9999, 0));
        for (int i = 1; i <= 15; i++) {
            assertEquals(i, s.signal(20.0 * i, 0));
        }
        // temperatura conta a partir de 0 °C
        SensorSettings t = SensorSettings.defaults(Quantity.TEMPERATURE);
        assertEquals(0, t.signal(270, 0));
        assertEquals(3, t.signal(273.15 + 100, 0));
        assertEquals(15, t.signal(273.15 + 500, 0));
    }

    @Test
    void limitsDoNotFlickerAroundTheLine() {
        SensorSettings above = with(Quantity.POWER, Mode.ABOVE, 1000);
        SensorSettings below = with(Quantity.POWER, Mode.BELOW, 1000);
        assertEquals(0, above.signal(999, 0));
        assertEquals(15, above.signal(1000, 0));
        assertEquals(15, above.signal(985, 15)); // ja ligado: segura
        assertEquals(0, above.signal(975, 15));
        assertEquals(15, below.signal(990, 0));
        assertEquals(15, below.signal(1015, 15));
        assertEquals(0, below.signal(1025, 15));
        int changes = 0;
        int last = 0;
        for (int i = 0; i < 1000; i++) {
            int now = above.signal(1000 + 10 * Math.sin(i), last);
            changes += now == last ? 0 : 1;
            last = now;
        }
        assertEquals(1, changes);
        // itens e estados sao inteiros: sem folga
        assertEquals(0, with(Quantity.ITEM_COUNT, Mode.ABOVE, 64).signal(63, 15));
    }

    @Test
    void nothingToMeasureIsAlwaysOff() {
        for (Quantity q : Quantity.values()) {
            for (Mode m : Mode.values()) {
                assertEquals(0, SensorSettings.defaults(q).withMode(m).signal(Double.NaN, 15));
            }
        }
        assertEquals(Mode.PROPORTIONAL, Mode.BELOW.next());
    }

    @Test
    void machineStatesHaveTheirOwnSignal() {
        SensorSettings s = SensorSettings.defaults(Quantity.MACHINE_STATE);
        for (MachineState m : MachineState.values()) {
            assertEquals(m.ordinal(), s.signal(Readings.machineState(m), 0));
            assertEquals(m, Readings.machineState(Readings.machineState(m)));
        }
        assertTrue(Readings.machineState(99) == null);
    }

    @Test
    void calibrationAndStorage() throws DataCorruptionException {
        SensorSettings s = with(Quantity.TORQUE, Mode.ABOVE, 500);
        assertEquals(750, s.calibrated(750).reference(), 0);
        assertEquals(s, s.calibrated(0));
        assertEquals(s, s.calibrated(Double.NaN));
        assertEquals(s, SensorSettings.fromStored(s.quantity().name(), s.mode().name(), s.reference()));
        assertThrows(DataCorruptionException.class, () -> SensorSettings.fromStored("X", "ABOVE", 1));
        assertThrows(DataCorruptionException.class, () -> SensorSettings.fromStored("TORQUE", "ABOVE", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> with(Quantity.TORQUE, Mode.ABOVE, 0));
    }

    @Test
    void shaftReadingsAreTheOnesFromTheSimulation() {
        ShaftGrid g = new ShaftGrid(4);
        GridPos engine = new GridPos(0, 0, 0);
        GridPos load = new GridPos(1, 0, 0);
        g.add(engine, NodeSpec.source(EngineSpec.STANDARD.torque(), 50_000, 1).withInertia(20), Set.of(Face.EAST));
        g.add(load, NodeSpec.load(new LoadProfile(500, 0, 0)).withInertia(5), Set.of(Face.WEST));
        for (int i = 0; i < 2000; i++) {
            g.advance(0.05);
        }
        Map<Quantity, Double> r = Readings.shaft(g.state(load));
        assertEquals(500, r.get(Quantity.TORQUE), 1e-6);
        assertTrue(r.get(Quantity.ROTATION_SPEED) > 150);
        // potencia = torque x rotacao, a partir das proprias leituras
        assertEquals(r.get(Quantity.TORQUE) * r.get(Quantity.ROTATION_SPEED) * Math.PI / 30, r.get(Quantity.POWER), 1e-3);
    }

    @Test
    void fluidAndElectricalReadingsKeepTheirMeaning() {
        Map<Quantity, Double> tank = Readings.tank(new TankState(500, 300, 150_000, 0.5, 0.4, false, true));
        assertEquals(Map.of(Quantity.TEMPERATURE, 300.0, Quantity.PRESSURE, 150_000.0, Quantity.FILL_FRACTION, 0.4), tank);
        assertEquals(Map.of(Quantity.FLUID_FLOW, 0.02), Readings.pipe(new PipeState(-20, -0.02, 1, 1e5, 10, 0, false)));
        ElectricalNetwork net = new ElectricalNetwork(4);
        int source = net.addNode(ElectricalNodeSpec.source(new SourceModel(240, 0.1)));
        int lamp = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.resistive(23.9)));
        net.connect(source, lamp, new CableSpec(1.0e-6, 1000));
        net.solve();
        Map<Quantity, Double> r = Readings.electricalNode(net.state(lamp));
        assertEquals(240 * 23.9 / 24, r.get(Quantity.VOLTAGE), 0.01);
        assertEquals(r.get(Quantity.VOLTAGE) * r.get(Quantity.CURRENT), r.get(Quantity.POWER), 0.01);
    }

    @Test
    void textUsesFriendlyUnits() {
        assertEquals("27 °C", QuantityFormat.of(Quantity.TEMPERATURE, 300));
        assertEquals("15.0 kW", QuantityFormat.of(Quantity.POWER, 15_000));
        assertEquals("1.50 MW", QuantityFormat.of(Quantity.POWER, 1.5e6));
        assertEquals("2.00 bar", QuantityFormat.of(Quantity.PRESSURE, 200_000));
        assertEquals("50%", QuantityFormat.of(Quantity.FILL_FRACTION, 0.5));
        assertEquals("250 RPM", QuantityFormat.of(Quantity.ROTATION_SPEED, 250.2));
    }
}
