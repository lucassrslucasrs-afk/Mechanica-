package com.mechanica.physics.electrical;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ElectricalTest {
    private static void near(double expected, double actual, double relTol) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.max(Math.abs(expected), 1e-300), expected + " vs " + actual);
    }

    @Test
    void fundamentalFormulas() {
        assertEquals(2300.0, ElectricalMath.power(230.0, 10.0), 1e-9);
        assertEquals(230.0, ElectricalMath.voltage(23.0, 10.0), 1e-9);
        assertEquals(10.0, ElectricalMath.current(230.0, 23.0), 1e-12);
        assertEquals(23.0, ElectricalMath.resistance(230.0, 10.0), 1e-12);
        assertEquals(3.6e6, ElectricalMath.energy(1000.0, 3600.0), 1e-6); // 1 kWh
        assertEquals(4.32e6, ElectricalMath.energyFromCharge(ElectricalMath.ampereHoursToCoulombs(100.0), 12.0), 1e-3);
        assertEquals(100.0 * 3600.0, ElectricalMath.chargeFromEnergy(4.32e6, 12.0), 1e-9);
    }

    @Test
    void powerIdentitiesAreConsistent() {
        for (double r = 0.1; r < 500; r *= 1.7) {
            for (double i = 0.01; i < 80; i *= 1.9) {
                double v = ElectricalMath.voltage(r, i);
                double p = ElectricalMath.power(v, i);
                near(p, ElectricalMath.powerFromCurrent(i, r), 1e-12);
                near(p, ElectricalMath.powerFromVoltage(v, r), 1e-12);
                near(i, ElectricalMath.current(v, r), 1e-12);
                near(r, ElectricalMath.resistance(v, i), 1e-12);
            }
        }
    }

    @Test
    void seriesParallelAndWire() {
        assertEquals(6.0, ElectricalMath.seriesResistance(1, 2, 3), 1e-12);
        assertEquals(2.0, ElectricalMath.parallelResistance(6, 3), 1e-12);
        assertEquals(5.0, ElectricalMath.parallelResistance(5), 1e-12);
        assertTrue(ElectricalMath.parallelResistance(10, 10, 10) < 10.0 / 2.9);
        // 100 m de cobre (5,96e7 S/m) com 1 mm²: R = 100 / (5,96e7 x 1e-6) = 1,678 ohm
        assertEquals(1.6779, ElectricalMath.wireResistance(100.0, 1e-6, 5.96e7), 1e-4);
        // a metade da secao dobra a resistencia; o dobro do comprimento tambem
        near(2.0 * ElectricalMath.wireResistance(100, 1e-6, 5.96e7), ElectricalMath.wireResistance(100, 0.5e-6, 5.96e7), 1e-12);
        near(2.0 * ElectricalMath.wireResistance(100, 1e-6, 5.96e7), ElectricalMath.wireResistance(200, 1e-6, 5.96e7), 1e-12);
        // ferro (1e7 S/m) conduz pior que cobre
        assertTrue(ElectricalMath.wireResistance(10, 1e-6, 1.0e7) > ElectricalMath.wireResistance(10, 1e-6, 5.96e7));
    }

    @Test
    void resistiveCircuitConservesEnergy() {
        SourceModel src = new SourceModel(12.0, 0.1);
        CircuitSolution s = SeriesCircuit.solveResistive(src, 0.4, 4.5); // Rs total = 5 ohm
        assertEquals(2.4, s.currentAmperes(), 1e-12);
        assertEquals(10.8, s.loadVoltageVolts(), 1e-12);
        assertEquals(25.92, s.loadPowerWatts(), 1e-9);
        assertEquals(28.8, s.sourcePowerWatts(), 1e-9);
        assertEquals(0.576, s.sourceLossWatts(), 1e-9);
        assertEquals(2.304, s.lineLossWatts(), 1e-9);
        assertEquals(0.9, s.efficiency(), 1e-12);
        assertEquals(s.sourcePowerWatts(), s.loadPowerWatts() + s.sourceLossWatts() + s.lineLossWatts(), 1e-12);
        assertTrue(s.demandMet());
        assertEquals(src.emfVolts() - 0.1 * 2.4, src.terminalVoltage(2.4), 1e-12);
    }

    @Test
    void maximumPowerTransferHappensWhenLoadEqualsSourceResistance() {
        SourceModel src = new SourceModel(12.0, 0.1);
        double rs = 0.1 + 0.4;
        double best = SeriesCircuit.solveResistive(src, 0.4, rs).loadPowerWatts();
        assertEquals(SeriesCircuit.maxDeliverablePower(src, 0.4), best, 1e-9); // 144 / (4 x 0,5) = 72 W
        assertEquals(72.0, best, 1e-9);
        for (double r = 0.05; r < 20; r *= 1.1) {
            assertTrue(SeriesCircuit.solveResistive(src, 0.4, r).loadPowerWatts() <= best + 1e-9);
        }
        // na maxima transferencia a eficiencia e so 50 %
        assertEquals(0.5, SeriesCircuit.solveResistive(src, 0.4, rs).efficiency(), 1e-12);
    }

    @Test
    void currentRisesAndVoltageSagsAsLoadResistanceFalls() {
        SourceModel src = new SourceModel(100.0, 0.5);
        double prevI = 0.0;
        double prevV = Double.MAX_VALUE;
        for (double r = 100; r >= 0.5; r /= 1.3) {
            CircuitSolution s = SeriesCircuit.solveResistive(src, 1.0, r);
            assertTrue(s.currentAmperes() > prevI);
            assertTrue(s.loadVoltageVolts() < prevV);
            assertTrue(s.currentAmperes() < src.emfVolts() / 1.5 + 1e-9); // limitada pelo curto na fonte+linha
            prevI = s.currentAmperes();
            prevV = s.loadVoltageVolts();
        }
    }

    @Test
    void constantPowerLoadMatchesTheResistiveSolutionAndCollapsesBeyondTheLimit() {
        SourceModel src = new SourceModel(12.0, 0.1);
        CircuitSolution s = SeriesCircuit.solveConstantPower(src, 0.4, 25.92);
        assertEquals(2.4, s.currentAmperes(), 1e-9);
        assertEquals(10.8, s.loadVoltageVolts(), 1e-9);
        assertEquals(25.92, s.loadPowerWatts(), 1e-9);
        assertTrue(s.demandMet());
        // exatamente no limite
        CircuitSolution edge = SeriesCircuit.solveConstantPower(src, 0.4, 72.0);
        assertTrue(edge.demandMet());
        assertEquals(72.0, edge.loadPowerWatts(), 1e-6);
        // alem do limite: colapso; entrega o maximo possivel
        CircuitSolution over = SeriesCircuit.solveConstantPower(src, 0.4, 100.0);
        assertFalse(over.demandMet());
        assertEquals(72.0, over.loadPowerWatts(), 1e-9);
        assertEquals(6.0, over.loadVoltageVolts(), 1e-9);
        assertEquals(12.0, over.currentAmperes(), 1e-9);
        // sem potencia: sem corrente, tensao de circuito aberto
        CircuitSolution idle = SeriesCircuit.solveConstantPower(src, 0.4, 0.0);
        assertEquals(0.0, idle.currentAmperes());
        assertEquals(12.0, idle.loadVoltageVolts(), 1e-12);
        // fonte e linha ideais: I = P/E
        assertEquals(5.0, SeriesCircuit.solveConstantPower(new SourceModel(12.0, 0.0), 0.0, 60.0).currentAmperes(), 1e-12);
    }

    @Test
    void higherVoltageCutsLineLossesByTheSquareOfTheRatio() {
        // mesma potencia (1000 W) pela mesma linha (1 ohm): 10x a tensao => ~100x menos perda
        CircuitSolution low = SeriesCircuit.solveConstantPower(new SourceModel(100.0, 0.0), 1.0, 1000.0);
        CircuitSolution high = SeriesCircuit.solveConstantPower(new SourceModel(1000.0, 0.0), 1.0, 1000.0);
        assertTrue(low.demandMet() && high.demandMet());
        double ratio = low.lineLossWatts() / high.lineLossWatts();
        // a 100 V a queda na linha ja e grande (11 % da potencia), o que eleva a corrente: razao > 100
        assertTrue(ratio > 100.0 && ratio < 150.0, "razao de perdas: " + ratio);
        assertTrue(high.efficiency() > low.efficiency());
        // com perdas pequenas nos dois casos a lei do quadrado vale quase exatamente
        CircuitSolution v1k = SeriesCircuit.solveConstantPower(new SourceModel(1000.0, 0.0), 1.0, 1000.0);
        CircuitSolution v10k = SeriesCircuit.solveConstantPower(new SourceModel(10000.0, 0.0), 1.0, 1000.0);
        assertEquals(100.0, v1k.lineLossWatts() / v10k.lineLossWatts(), 0.5);
        // conservacao em ambos
        for (CircuitSolution s : new CircuitSolution[] {low, high}) {
            assertEquals(s.sourcePowerWatts(), s.loadPowerWatts() + s.sourceLossWatts() + s.lineLossWatts(), 1e-9);
        }
    }

    @Test
    void longerLinesLoseMore() {
        SourceModel src = new SourceModel(230.0, 0.05);
        double prev = 0.0;
        for (double len = 10; len <= 1000; len *= 2) {
            double r = ElectricalMath.wireResistance(len, 2.5e-6, 5.96e7);
            CircuitSolution s = SeriesCircuit.solveConstantPower(src, r, 2000.0);
            assertTrue(s.lineLossWatts() > prev);
            prev = s.lineLossWatts();
        }
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.current(10.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.resistance(10.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.parallelResistance(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.seriesResistance());
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.seriesResistance(1.0, -1.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.wireResistance(1.0, 0.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> ElectricalMath.chargeFromEnergy(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new SourceModel(0.0, 0.1));
        assertThrows(IllegalArgumentException.class, () -> new SourceModel(12.0, -0.1));
        assertThrows(IllegalArgumentException.class, () -> SeriesCircuit.solveResistive(new SourceModel(12, 0.1), 0.1, 0.0));
        assertThrows(IllegalArgumentException.class, () -> SeriesCircuit.solveConstantPower(new SourceModel(12, 0.1), 0.1, -1.0));
        assertEquals(Double.POSITIVE_INFINITY, new SourceModel(12.0, 0.0).shortCircuitCurrent());
        assertEquals(120.0, new SourceModel(12.0, 0.1).shortCircuitCurrent(), 1e-9);
    }
}
