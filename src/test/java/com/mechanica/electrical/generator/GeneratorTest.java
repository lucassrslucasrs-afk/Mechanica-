package com.mechanica.electrical.generator;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.DriveSolver;
import com.mechanica.physics.power.OperatingPoint;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.power.Transmission;
import com.mechanica.physics.rotation.Rotation;
import org.junit.jupiter.api.Test;

class GeneratorTest {
    private static final TorqueSource MOTOR = new TorqueSource(10.0, 100.0, 4.0, 0.9, 1000.0);
    private static final double PIN = 10_000.0;
    private static final Transmission DIRECT = new Transmission(1.0, 1.0);

    private static DcGenerator gen(double tc, double bv, double iRated, double maxRpm) {
        return new DcGenerator(0.5, 0.1, tc, bv, iRated, maxRpm);
    }

    private static DcGenerator gen() {
        return gen(0.0, 0.0, 100.0, 2000.0);
    }

    private static void near(double expected, double actual, double relTol, String ctx) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.max(Math.abs(expected), 1e-12), ctx + ": " + expected + " vs " + actual);
    }

    // ---------- conversor generico ----------

    @Test
    void thermalConverterBehavesLikeAHeatEngine() {
        ConversionModel steam = new ConversionModel(1000.0, 0.35, 0.02, 0.0, 1200.0, 50.0);
        assertEquals(0.35, steam.efficiencyAt(1000.0), 1e-12);
        double in = steam.inputRequired(1000.0);
        assertEquals(1000.0 / 0.35, in, 1e-9);
        ConversionResult r = steam.convert(in);
        assertEquals(1000.0, r.outputWatts(), 1e-6);
        assertEquals(in, r.inputUsedWatts() + r.curtailedWatts(), 1e-9);
        assertEquals(r.inputUsedWatts(), r.outputWatts() + r.lossWatts(), 1e-9);
        // eficiencia sobe com a carga (perdas fixas pesam em carga baixa)
        assertTrue(steam.efficiencyAt(100.0) < steam.efficiencyAt(500.0));
        assertTrue(steam.efficiencyAt(500.0) < steam.efficiencyAt(1000.0));
    }

    @Test
    void electricalMachinePeaksBelowRatedLoad() {
        ConversionModel machine = new ConversionModel(1000.0, 0.92, 0.01, 1.0, 1500.0, 0.0);
        assertEquals(0.92, machine.efficiencyAt(1000.0), 1e-12);
        assertTrue(machine.efficiencyAt(300.0) > machine.efficiencyAt(1000.0)); // pico em carga parcial
        assertTrue(machine.efficiencyAt(300.0) > machine.efficiencyAt(30.0));
    }

    @Test
    void convertersNeedARealInputAndRespectTheirLimits() {
        ConversionModel steam = new ConversionModel(1000.0, 0.35, 0.02, 0.0, 1200.0, 50.0);
        assertEquals(ConversionResult.NONE.outputWatts(), steam.convert(0.0).outputWatts());
        assertEquals(0.0, steam.convert(49.0).outputWatts());      // abaixo do limiar de partida
        assertEquals(0.0, steam.convert(10.0).outputWatts());
        assertEquals(49.0, steam.convert(49.0).curtailedWatts(), 1e-12);
        // 1 MW de entrada: saida limitada ao pico, o resto fica sem uso
        ConversionResult huge = steam.convert(1.0e6);
        assertEquals(1200.0, huge.outputWatts(), 1e-9);
        assertEquals(1.0e6, huge.inputUsedWatts() + huge.curtailedWatts(), 1e-6);
        // nunca ha mais saida do que entrada, e a saida cresce com a entrada
        double prev = 0.0;
        for (double in = 0; in <= 6000; in += 25) {
            ConversionResult r = steam.convert(in);
            assertTrue(r.outputWatts() <= in);
            assertTrue(r.lossWatts() >= 0.0);
            assertTrue(r.outputWatts() >= prev - 1e-9);
            assertEquals(r.inputUsedWatts(), r.outputWatts() + r.lossWatts(), 1e-9);
            prev = r.outputWatts();
        }
    }

    @Test
    void inverseOfTheConverterIsConsistent() {
        for (double share : new double[] {0.0, 0.5, 1.0}) {
            ConversionModel m = new ConversionModel(800.0, 0.6, 0.05, share, 1000.0, 0.0);
            for (double out = 10; out <= 1000; out += 45) {
                ConversionResult r = m.convert(m.inputRequired(out));
                assertEquals(out, r.outputWatts(), 1e-6 * out, "quadratic share " + share);
            }
        }
    }

    // ---------- gerador CC ----------

    @Test
    void generatorPhysics() {
        DcGenerator g = gen(0.2, 0.002, 50.0, 1000.0);
        assertEquals(0.5 * 10.0, g.emf(10.0), 1e-12);
        assertEquals(g.emf(-10.0), g.emf(10.0));                 // polaridade retificada
        assertTrue(g.sourceModel(0.0).isEmpty());                // sem rotacao nao ha EMF
        assertEquals(new SourceModel(5.0, 0.1), g.sourceModel(10.0).orElseThrow());
        assertEquals(0.5 * 4.0 + 0.2 + 0.002 * 10.0, g.shaftTorque(10.0, 4.0), 1e-12);
        assertEquals(GeneratorStatus.IDLE, g.status(0.0, 0.0));
        assertEquals(GeneratorStatus.RUNNING, g.status(10.0, 40.0));
        assertEquals(GeneratorStatus.OVERLOAD, g.status(10.0, 60.0));
        assertEquals(GeneratorStatus.OVERSPEED, g.status(Rotation.rpmToRadPerSecond(1500.0), 1.0));
        assertEquals(0.25 / 5.0 + 0.002, g.equivalentMechanicalLoad(5.0).viscous(), 1e-12);
    }

    // ---------- grupo gerador mecanico-eletrico ----------

    @Test
    void directDriveMatchesTheClosedFormAndConservesEnergyAcrossDomains() {
        PowerPlant plant = new PowerPlant(MOTOR, DIRECT, gen(), 0.4, ElectricalLoad.resistive(4.5));
        PlantSolution s = plant.solve(PIN);
        // b_eq = k²/R_total = 0,25 / 5 = 0,05 ; w = T0 / (b_eq + T0/w_vazio) = 10 / 0,15
        assertEquals(10.0 / 0.15, s.generatorOmega(), 1e-6);
        assertEquals(0.5 * 10.0 / 0.15, s.emfVolts(), 1e-6);
        assertEquals(s.emfVolts() / 5.0, s.currentAmperes(), 1e-6);
        assertEquals(200.0, s.loadPowerWatts(), 1e-4);
        assertEquals(30.0, s.loadVoltageVolts(), 1e-5);
        assertEquals(GeneratorStatus.RUNNING, s.status());
        assertTrue(s.demandMet());
        // mecanica = eletrica interna + atrito; eletrica interna = carga + perdas
        near(s.generatorShaftPowerWatts(), s.emfVolts() * s.currentAmperes() + s.frictionPowerWatts(), 1e-9, "eixo do gerador");
        near(s.emfVolts() * s.currentAmperes(), s.loadPowerWatts() + s.armatureLossWatts() + s.lineLossWatts(), 1e-9, "balanco eletrico");
        near(222.2222, s.motorShaftPowerWatts(), 1e-6, "potencia no motor");
        near(0.9, s.overallEfficiency(), 1e-9, "eficiencia global");
        assertEquals(0.0, s.gearboxLossWatts(), 1e-9);
    }

    @Test
    void agreesWithTheMechanicalSolverOfModule13UsingTheEquivalentLoad() {
        DcGenerator g = gen();
        PlantSolution s = new PowerPlant(MOTOR, DIRECT, g, 0.4, ElectricalLoad.resistive(4.5)).solve(PIN);
        OperatingPoint op = DriveSolver.solve(MOTOR, g.equivalentMechanicalLoad(0.1 + 0.4 + 4.5), PIN);
        assertEquals(op.omega(), s.generatorOmega(), 1e-6);
        assertEquals(op.mechanicalPowerWatts(), s.motorShaftPowerWatts(), 1e-5);
    }

    @Test
    void gearboxRatioAndEfficiencyShiftTheOperatingPoint() {
        double ratio = 2.0;
        double eta = 0.95;
        PlantSolution s = new PowerPlant(MOTOR, new Transmission(ratio, eta), gen(), 0.4, ElectricalLoad.resistive(4.5)).solve(PIN);
        double beq = 0.25 / 5.0;
        double wm = 10.0 * ratio * eta / (beq / ratio + 10.0 * ratio * eta / 100.0);
        assertEquals(wm, s.motorOmega(), 1e-6);
        assertEquals(wm / ratio, s.generatorOmega(), 1e-6);
        near(s.motorShaftPowerWatts() * eta, s.generatorShaftPowerWatts(), 1e-12, "perda da caixa");
        near(s.motorShaftPowerWatts() * (1 - eta), s.gearboxLossWatts(), 1e-9, "perda da caixa (W)");
        near(s.generatorShaftPowerWatts(), s.emfVolts() * s.currentAmperes(), 1e-9, "eixo = eletrica interna");
    }

    @Test
    void frictionTakesItsShareOfTheMechanicalPower() {
        DcGenerator g = gen(0.2, 0.002, 100.0, 2000.0);
        PlantSolution s = new PowerPlant(MOTOR, DIRECT, g, 0.4, ElectricalLoad.resistive(4.5)).solve(PIN);
        assertEquals(9.8 / 0.152, s.generatorOmega(), 1e-6);
        assertTrue(s.frictionPowerWatts() > 0.0);
        near(s.generatorShaftPowerWatts(), s.emfVolts() * s.currentAmperes() + s.frictionPowerWatts(), 1e-9, "balanco com atrito");
    }

    @Test
    void constantPowerLoadSettlesAtTheSameStablePoint() {
        PlantSolution r = new PowerPlant(MOTOR, DIRECT, gen(), 0.4, ElectricalLoad.resistive(4.5)).solve(PIN);
        PlantSolution p = new PowerPlant(MOTOR, DIRECT, gen(), 0.4, ElectricalLoad.constantPower(200.0)).solve(PIN);
        assertEquals(r.generatorOmega(), p.generatorOmega(), 1e-6);
        assertEquals(200.0, p.loadPowerWatts(), 1e-5);
        assertTrue(p.demandMet());
    }

    @Test
    void demandBeyondTheCircuitLimitCollapsesButStillConservesEnergy() {
        PlantSolution s = new PowerPlant(MOTOR, DIRECT, gen(), 0.4, ElectricalLoad.constantPower(5000.0)).solve(PIN);
        assertFalse(s.demandMet());
        assertTrue(s.loadPowerWatts() < 5000.0);
        near(s.emfVolts() * s.currentAmperes(), s.loadPowerWatts() + s.armatureLossWatts() + s.lineLossWatts(), 1e-9, "balanco");
        near(s.generatorShaftPowerWatts(), s.emfVolts() * s.currentAmperes() + s.frictionPowerWatts(), 1e-6, "eixo");
    }

    @Test
    void noRealEnergySourceMeansNoOutput() {
        PowerPlant plant = new PowerPlant(MOTOR, DIRECT, gen(), 0.4, ElectricalLoad.resistive(4.5));
        for (double pin : new double[] {0.0, -5.0}) {
            PlantSolution s = plant.solve(pin);
            assertFalse(s.running());
            assertEquals(0.0, s.loadPowerWatts());
            assertEquals(0.0, s.emfVolts());
            assertEquals(GeneratorStatus.IDLE, s.status());
        }
        // atrito de partida maior que o torque da fonte: nao parte
        PlantSolution stuck = new PowerPlant(MOTOR, DIRECT, gen(12.0, 0.0, 100.0, 2000.0), 0.4, ElectricalLoad.resistive(4.5)).solve(PIN);
        assertFalse(stuck.running());
        assertEquals(0.0, stuck.loadPowerWatts());
        // alimentacao muito fraca reduz o torque e a potencia entregue
        PlantSolution weak = plant.solve(100.0);
        assertTrue(weak.loadPowerWatts() < plant.solve(PIN).loadPowerWatts());
        assertTrue(weak.motorShaftPowerWatts() <= 0.9 * 100.0 + 1e-9); // limite de potencia da fonte
    }

    @Test
    void operatingLimitsAreReported() {
        assertEquals(GeneratorStatus.OVERLOAD,
                new PowerPlant(MOTOR, DIRECT, gen(0, 0, 5.0, 2000.0), 0.4, ElectricalLoad.resistive(4.5)).solve(PIN).status());
        assertEquals(GeneratorStatus.OVERSPEED,
                new PowerPlant(MOTOR, DIRECT, gen(0, 0, 100.0, 100.0), 0.4, ElectricalLoad.resistive(4.5)).solve(PIN).status());
    }

    @Test
    void conservationHoldsAcrossRatiosEfficienciesAndLoads() {
        ElectricalLoad[] loads = {ElectricalLoad.resistive(2.0), ElectricalLoad.resistive(4.5), ElectricalLoad.resistive(20.0),
                ElectricalLoad.constantPower(100.0), ElectricalLoad.constantPower(300.0)};
        int checked = 0;
        for (double ratio : new double[] {0.5, 1.0, 2.0, 4.0}) {
            for (double eta : new double[] {1.0, 0.9}) {
                for (double tc : new double[] {0.0, 0.1}) {
                    for (ElectricalLoad l : loads) {
                        PlantSolution s = new PowerPlant(MOTOR, new Transmission(ratio, eta), gen(tc, 0.001, 100.0, 5000.0), 0.4, l).solve(PIN);
                        String ctx = "razao " + ratio + " eta " + eta + " Tc " + tc + " carga " + l;
                        if (!s.running()) {
                            continue;
                        }
                        checked++;
                        near(s.generatorShaftPowerWatts(), s.emfVolts() * s.currentAmperes() + s.frictionPowerWatts(), 1e-6, ctx + " eixo");
                        near(s.emfVolts() * s.currentAmperes(), s.loadPowerWatts() + s.armatureLossWatts() + s.lineLossWatts(), 1e-6, ctx + " eletrico");
                        near(s.motorShaftPowerWatts(), s.generatorShaftPowerWatts() + s.gearboxLossWatts(), 1e-9, ctx + " caixa");
                        assertTrue(s.overallEfficiency() <= 1.0 && s.overallEfficiency() > 0.0, ctx);
                        assertTrue(s.motorShaftPowerWatts() <= 0.9 * PIN + 1e-6, ctx);
                    }
                }
            }
        }
        assertTrue(checked >= 70, "poucos casos realmente verificados: " + checked + " de 80");
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new DcGenerator(0, 0.1, 0, 0, 10, 100));
        assertThrows(IllegalArgumentException.class, () -> new DcGenerator(1, -1, 0, 0, 10, 100));
        assertThrows(IllegalArgumentException.class, () -> new DcGenerator(1, 0.1, 0, 0, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(0, 0.5, 0, 0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(100, 1.0, 0, 0, 100, 0));
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(100, 0.5, 2.0, 0, 100, 0)); // perdas fixas > perdas nominais
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(100, 0.5, 0, 1.5, 100, 0));
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(100, 0.5, 0, 0, 50, 0));
        assertThrows(IllegalArgumentException.class, () -> new PowerPlant(MOTOR, new Transmission(-1.0, 1.0), gen(), 0.4, ElectricalLoad.resistive(4.5)));
        assertThrows(IllegalArgumentException.class, () -> new PowerPlant(MOTOR, DIRECT, gen(), -1.0, ElectricalLoad.resistive(4.5)));
        assertThrows(IllegalArgumentException.class, () -> new ConversionModel(100, 0.5, 0, 0, 100, 0).convert(Double.NaN));
    }
}
