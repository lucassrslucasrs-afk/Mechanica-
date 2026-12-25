package com.mechanica.electrical.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.energy.EnergyType;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.electrical.CableSpec;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.ElectricalNetwork;
import com.mechanica.electrical.ElectricalNodeSpec;
import com.mechanica.electrical.NodeElectricalState;
import com.mechanica.materials.wear.ComponentCondition;
import com.mechanica.physics.electrical.SourceModel;
import org.junit.jupiter.api.Test;

class BatteryTest {
    private static final BatterySpec SPEC = BatteryTier.BASIC.spec();
    private static final double AMB = 293.15;

    private static void near(double expected, double actual, double relTol, String ctx) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.max(Math.abs(expected), 1e-12), ctx + ": " + expected + " vs " + actual);
    }

    private static BatteryState half() {
        return BatteryState.fresh(SPEC.capacityJoules() / 2, AMB);
    }

    @Test
    void lightFollowsTheWorkWithoutFlickering() {
        assertEquals(BatteryActivity.IDLE, BatteryActivity.of(0.0, 2000.0, false, BatteryActivity.IDLE));
        assertEquals(BatteryActivity.CHARGING, BatteryActivity.of(-500.0, 2000.0, false, BatteryActivity.IDLE));
        assertEquals(BatteryActivity.GIVING, BatteryActivity.of(500.0, 2000.0, false, BatteryActivity.CHARGING));
        assertEquals(BatteryActivity.IDLE, BatteryActivity.of(6.0, 2000.0, false, BatteryActivity.IDLE));
        assertEquals(BatteryActivity.GIVING, BatteryActivity.of(6.0, 2000.0, false, BatteryActivity.GIVING), "perto do limite, continua como estava");
        assertEquals(BatteryActivity.FAULT, BatteryActivity.of(500.0, 2000.0, true, BatteryActivity.GIVING));
    }

    @Test
    void wornOrHotBatterySaysItStopped() {
        assertFalse(new MainsBattery(BatteryTier.BASIC, half()).stopped());
        assertTrue(new MainsBattery(BatteryTier.BASIC, new BatteryState(1000.0, AMB, SPEC.endOfLifeHealth(), 0.0)).stopped());
        assertTrue(new MainsBattery(BatteryTier.BASIC, new BatteryState(1000.0, 400.0, 1.0, 0.0)).stopped());
    }

    @Test
    void tiersAreValidAndOrdered() {
        BatterySpec prev = null;
        for (BatteryTier t : BatteryTier.values()) {
            BatterySpec s = t.spec();
            if (prev != null) {
                assertTrue(s.capacityJoules() > prev.capacityJoules());
                assertTrue(s.maxDischargePowerWatts() > prev.maxDischargePowerWatts());
                assertTrue(s.dischargeEfficiency() > prev.dischargeEfficiency());
                assertTrue(s.internalResistanceOhms() < prev.internalResistanceOhms());
                assertTrue(s.fadePerEquivalentCycle() < prev.fadePerEquivalentCycle());
            }
            assertTrue(s.maxDischargePowerWatts() * 60 < s.capacityJoules() * 1.0e3); // descarga plena dura > 1 min
            prev = s;
        }
    }

    @Test
    void openCircuitVoltageFollowsTheStateOfCharge() {
        assertEquals(0.9 * 12.0, Battery.openCircuitVoltage(SPEC, 0.0), 1e-12);
        assertEquals(1.0 * 12.0, Battery.openCircuitVoltage(SPEC, 0.5), 1e-12);
        assertEquals(1.1 * 12.0, Battery.openCircuitVoltage(SPEC, 1.0), 1e-12);
        assertEquals(Battery.openCircuitVoltage(SPEC, 1.0), Battery.openCircuitVoltage(SPEC, 7.0), 0.0);
        assertEquals(0.5, Battery.stateOfCharge(SPEC, half()), 1e-12);
        assertEquals(new SourceModel(12.0, 0.05), Battery.sourceModel(SPEC, half()));
    }

    @Test
    void dischargeAndChargeUseTheEfficiencies() {
        BatteryStep d = Battery.step(SPEC, half(), 1000.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0, false);
        assertEquals(1000.0, d.acceptedPowerWatts(), 1e-12);
        assertEquals(half().storedJoules() - 1000.0 * 10.0 / 0.90, d.newState().storedJoules(), 1e-6);
        assertEquals(1000.0 * (1 / 0.90 - 1), d.lossWatts(), 1e-9);
        assertEquals(BatteryLimit.NONE, d.limit());
        BatteryStep c = Battery.step(SPEC, half(), -500.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0, false);
        assertEquals(-500.0, c.acceptedPowerWatts(), 1e-12);
        assertEquals(half().storedJoules() + 0.85 * 500.0 * 10.0, c.newState().storedJoules(), 1e-6);
        assertEquals(500.0 * 0.15, c.lossWatts(), 1e-9);
    }

    @Test
    void roundTripEfficiencyIsTheProductOfBoth() {
        BatteryState s = BatteryState.fresh(0.0, AMB);
        double in = 0.0;
        for (int i = 0; i < 100; i++) {
            BatteryStep st = Battery.step(SPEC, s, -500.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0, false);
            in += -st.acceptedPowerWatts() * 10.0;
            s = st.newState();
        }
        assertEquals(500.0 * 1000.0, in, 1e-6);
        double out = 0.0;
        for (int i = 0; i < 100000 && s.storedJoules() > 1e-9; i++) {
            BatteryStep st = Battery.step(SPEC, s, 400.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0, false);
            out += st.acceptedPowerWatts() * 10.0;
            s = st.newState();
        }
        near(in * 0.85 * 0.90, out, 1e-9, "ida e volta");
        assertTrue(s.storedJoules() < 1e-6);
    }

    @Test
    void limitsAndReasons() {
        BatteryStep over = Battery.step(SPEC, half(), 5000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(2000.0, over.acceptedPowerWatts(), 1e-9);
        assertEquals(BatteryLimit.POWER, over.limit());
        BatteryStep overCharge = Battery.step(SPEC, half(), -9000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(-1500.0, overCharge.acceptedPowerWatts(), 1e-9);
        BatteryStep empty = Battery.step(SPEC, BatteryState.fresh(0.0, AMB), 100.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(0.0, empty.acceptedPowerWatts());
        assertEquals(BatteryLimit.EMPTY, empty.limit());
        BatteryStep full = Battery.step(SPEC, BatteryState.fresh(SPEC.capacityJoules(), AMB), -100.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(0.0, full.acceptedPowerWatts());
        assertEquals(BatteryLimit.FULL, full.limit());
        // so ha 100 J: potencia aceita = 100 x 0,9 / 1 s = 90 W
        BatteryStep last = Battery.step(SPEC, BatteryState.fresh(100.0, AMB), 1000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(90.0, last.acceptedPowerWatts(), 1e-9);
        assertEquals(BatteryLimit.CAPACITY, last.limit());
        assertEquals(0.0, last.newState().storedJoules(), 1e-9);
        // so cabem 100 J: potencia aceita = 100 / (0,85 x 1 s)
        BatteryStep topUp = Battery.step(SPEC, BatteryState.fresh(SPEC.capacityJoules() - 100.0, AMB), -1000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(-100.0 / 0.85, topUp.acceptedPowerWatts(), 1e-9);
        assertEquals(SPEC.capacityJoules(), topUp.newState().storedJoules(), 1e-6);
    }

    @Test
    void portModeBlocksTheForbiddenDirection() {
        BatteryStep noDischarge = Battery.step(SPEC, half(), 100.0, PortMode.INPUT_ONLY, 1.0, AMB, 0.0, false);
        assertEquals(0.0, noDischarge.acceptedPowerWatts());
        assertEquals(BatteryLimit.PORT_MODE, noDischarge.limit());
        BatteryStep noCharge = Battery.step(SPEC, half(), -100.0, PortMode.OUTPUT_ONLY, 1.0, AMB, 0.0, false);
        assertEquals(0.0, noCharge.acceptedPowerWatts());
        assertEquals(BatteryLimit.PORT_MODE, noCharge.limit());
        assertEquals(-100.0, Battery.step(SPEC, half(), -100.0, PortMode.INPUT_ONLY, 1.0, AMB, 0.0, false).acceptedPowerWatts(), 1e-9);
    }

    @Test
    void temperatureWindowDeratesAndTripsTheProtection() {
        TemperatureWindow w = SPEC.window();
        assertEquals(1.0, w.powerFactor(293.15), 0.0);
        assertEquals(0.5, w.powerFactor(253.15), 1e-12);   // meio do caminho frio
        assertEquals(0.5, w.powerFactor(330.65), 1e-12);   // meio do caminho quente
        assertEquals(0.0, w.powerFactor(233.15), 0.0);
        assertEquals(0.0, w.powerFactor(343.15), 0.0);
        double prevHot = 1.0;
        for (double t = 318.15; t <= 343.15; t += 0.5) {
            double f = w.powerFactor(t);
            assertTrue(f <= prevHot + 1e-12);
            prevHot = f;
        }
        BatteryState cold = BatteryState.fresh(SPEC.capacityJoules() / 2, 253.15);
        assertEquals(1000.0, Battery.step(SPEC, cold, 1000.0, PortMode.BIDIRECTIONAL, 1.0, 253.15, 0.0, false).acceptedPowerWatts(), 1e-9);
        assertEquals(1000.0, Battery.step(SPEC, cold, 5000.0, PortMode.BIDIRECTIONAL, 1.0, 253.15, 0.0, false).acceptedPowerWatts(), 1e-9); // 2000 x 0,5
        BatteryStep tripped = Battery.step(SPEC, BatteryState.fresh(5e5, 345.0), 1000.0, PortMode.BIDIRECTIONAL, 1.0, 293.15, 0.0, false);
        assertEquals(0.0, tripped.acceptedPowerWatts());
        assertEquals(BatteryLimit.TEMPERATURE, tripped.limit());
        assertEquals(1.0, w.agingFactor(318.15), 0.0);
        assertEquals(10.0, w.agingFactor(343.15), 1e-12);
    }

    @Test
    void thermalModelMatchesTheExponentialClosedForm() {
        // C = 20 000 J/K, h = 15 W/K, 300 W de calor => T_inf = amb + 20 K ; tau = C/h = 1333,3 s
        double t = Battery.relaxTemperature(SPEC, AMB, 300.0, AMB, 20_000.0 / 15.0);
        assertEquals(AMB + 20.0 * (1 - Math.exp(-1.0)), t, 1e-9);
        assertEquals(AMB + 20.0, Battery.relaxTemperature(SPEC, AMB, 300.0, AMB, 1.0e9), 1e-6);
        // sem aquecimento volta ao ambiente
        assertEquals(AMB, Battery.relaxTemperature(SPEC, AMB + 30.0, 0.0, AMB, 1.0e9), 1e-6);
        // passo grande e muitos passos pequenos concordam
        double many = AMB;
        for (int i = 0; i < 1000; i++) many = Battery.relaxTemperature(SPEC, many, 300.0, AMB, 1.0);
        assertEquals(Battery.relaxTemperature(SPEC, AMB, 300.0, AMB, 1000.0), many, 1e-9);
    }

    @Test
    void dischargeHeatsTheBatteryAndCoolingRestoresIt() {
        BatteryState s = half();
        for (int i = 0; i < 600; i++) {
            s = Battery.step(SPEC, s, 2000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0).newState();
        }
        assertTrue(s.temperatureKelvin() > AMB + 1.0);
        assertTrue(s.temperatureKelvin() < SPEC.window().hotCutoffKelvin());
        double hot = s.temperatureKelvin();
        for (int i = 0; i < 20000; i++) {
            s = Battery.step(SPEC, s, 0.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0).newState();
        }
        assertTrue(s.temperatureKelvin() < hot);
        assertEquals(AMB, s.temperatureKelvin(), 0.01);
    }

    @Test
    void selfDischargeIsExponentialAndOnlyWhenPassive() {
        BatteryState s = half();
        BatteryState after = Battery.step(SPEC, s, 0.0, PortMode.BIDIRECTIONAL, 86400.0, AMB, 0.0).newState();
        assertEquals(s.storedJoules() * Math.exp(-2.0e-7 * 86400.0), after.storedJoules(), 1e-6);
        BatteryState noPassive = Battery.step(SPEC, s, 0.0, PortMode.BIDIRECTIONAL, 86400.0, AMB, 0.0, false).newState();
        assertEquals(s.storedJoules(), noPassive.storedJoules(), 0.0);
    }

    @Test
    void agingReducesCapacityAndHotCyclesAgeFaster() {
        // ciclos completos: carga a 1500 W ate encher, descarga a 2000 W ate esvaziar (temperatura fica na faixa normal)
        double cycleEnergy = 2 * SPEC.capacityJoules();
        BatteryState s = BatteryState.fresh(0.0, AMB);
        double maxTemperature = 0.0;
        while (s.throughputJoules() < 100 * cycleEnergy) {
            while (s.storedJoules() < Battery.usableCapacityJoules(SPEC, s) - 1.0) {
                s = Battery.step(SPEC, s, -1500.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0).newState();
                maxTemperature = Math.max(maxTemperature, s.temperatureKelvin());
            }
            while (s.storedJoules() > 1.0) {
                s = Battery.step(SPEC, s, 2000.0, PortMode.BIDIRECTIONAL, 10.0, AMB, 0.0).newState();
                maxTemperature = Math.max(maxTemperature, s.temperatureKelvin());
            }
        }
        assertTrue(maxTemperature < SPEC.window().fullPowerUntilKelvin(), "esquentou demais: " + maxTemperature);
        double cycles = s.throughputJoules() / cycleEnergy;
        assertEquals(1.0 - 2.0e-4 * cycles, s.health(), 1e-9);
        assertTrue(s.health() < 0.985 && s.health() > 0.97, "saude: " + s.health());
        assertTrue(Battery.usableCapacityJoules(SPEC, s) < SPEC.capacityJoules());
        // a mesma energia movimentada perto do corte quente envelhece muito mais
        BatteryState hotS = new BatteryState(SPEC.capacityJoules() / 2, 340.0, 1.0, 0.0);
        BatteryStep hotStep = Battery.step(SPEC, hotS, 1000.0, PortMode.BIDIRECTIONAL, 1.0, 340.0, 0.0, false);
        BatteryStep coolStep = Battery.step(SPEC, half(), 1000.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        // a quente a potencia e reduzida pelo derating; compara-se a perda de saude POR ENERGIA movimentada
        double hotFadePerJoule = (1.0 - hotStep.newState().health()) / hotStep.newState().throughputJoules();
        double coolFadePerJoule = (1.0 - coolStep.newState().health()) / coolStep.newState().throughputJoules();
        assertTrue(hotFadePerJoule > 5.0 * coolFadePerJoule, "razao: " + hotFadePerJoule / coolFadePerJoule);
        assertTrue(hotStep.acceptedPowerWatts() < 1000.0); // derating termico em ação
    }

    @Test
    void wornOutBatteriesStopWorkingAndReportTheCondition() {
        assertEquals(ComponentCondition.NEW, Battery.condition(SPEC, BatteryState.fresh(0, AMB)));
        BatteryState old = new BatteryState(1.0e5, AMB, 0.84, 1e9);
        assertEquals(ComponentCondition.WORN, Battery.condition(SPEC, old)); // desgaste (1-0,84)/0,3 = 0,53
        BatteryState dead = new BatteryState(1.0e5, AMB, 0.70, 1e9);
        assertEquals(ComponentCondition.INOPERABLE, Battery.condition(SPEC, dead));
        BatteryStep s = Battery.step(SPEC, dead, 500.0, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0, false);
        assertEquals(0.0, s.acceptedPowerWatts());
        assertEquals(BatteryLimit.WORN_OUT, s.limit());
        assertEquals(0.0, Battery.maxChargePower(SPEC, dead));
    }

    @Test
    void banksScaleVoltageCapacityAndResistance() {
        BatterySpec bank = SPEC.bank(4, 2); // 4s2p
        assertEquals(4 * 12.0, bank.nominalVoltage(), 1e-12);
        assertEquals(8 * SPEC.capacityJoules(), bank.capacityJoules(), 1e-6);
        assertEquals(8 * SPEC.maxDischargePowerWatts(), bank.maxDischargePowerWatts(), 1e-9);
        assertEquals(0.05 * 4 / 2, bank.internalResistanceOhms(), 1e-12);
        assertEquals(8 * SPEC.thermalMassJPerK(), bank.thermalMassJPerK(), 1e-9);
        assertEquals(SPEC.chargeEfficiency(), bank.chargeEfficiency());
        // a energia por celula nao muda: capacidade / (celulas x tensao) = mesma carga por celula
        assertEquals(SPEC.capacityJoules() / SPEC.nominalVoltage(), bank.capacityJoules() / bank.nominalVoltage() / 2, 1e-6);
        assertEquals(SPEC, SPEC.bank(1, 1));
        assertThrows(IllegalArgumentException.class, () -> SPEC.bank(0, 1));
    }

    // ---------- contrato IEnergyStorageNode (Modulo 05) ----------

    private static BatteryStorageNode node(double stored, PortMode mode) {
        return new BatteryStorageNode(new EnergyType("energy.test"), SPEC, BatteryState.fresh(stored, AMB), mode, 0.05, AMB);
    }

    @Test
    void storageNodeHonoursTheEnergyContract() {
        BatteryStorageNode n = node(SPEC.capacityJoules() / 2, PortMode.BIDIRECTIONAL);
        double before = n.storedJoules();
        assertEquals(50.0, n.extractEnergy(50.0, true), 1e-9);          // 1000 W durante 0,05 s
        assertEquals(before, n.storedJoules(), 0.0);                     // simular nao muda o estado
        assertEquals(50.0, n.extractEnergy(50.0, false), 1e-9);
        assertEquals(before - 50.0 / 0.90, n.storedJoules(), 1e-9);      // sai 1/eta_d do armazenamento
        // limite de potencia por tick: 2000 W x 0,05 s = 100 J
        assertEquals(100.0, n.extractEnergy(10_000.0, false), 1e-9);
        // carga: 1500 W x 0,05 s = 75 J aceitos, armazena 0,85 deles
        double s1 = n.storedJoules();
        assertEquals(75.0, n.insertEnergy(10_000.0, false), 1e-9);
        assertEquals(s1 + 0.85 * 75.0, n.storedJoules(), 1e-9);
        assertEquals(1500.0, n.demandPowerWatts(), 1e-9);
        assertEquals(2000.0, n.maxOutputPowerWatts(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> n.extractEnergy(-1.0, false));
        assertThrows(IllegalArgumentException.class, () -> n.insertEnergy(Double.NaN, false));
    }

    @Test
    void storageNodeNeverCreatesEnergyOverManyCalls() {
        BatteryStorageNode n = node(0.0, PortMode.BIDIRECTIONAL);
        double in = 0, out = 0;
        for (int i = 0; i < 20000; i++) {
            in += n.insertEnergy(60.0 + (i % 17), false);
            out += n.extractEnergy(40.0 + (i % 11), false);
            assertTrue(n.storedJoules() >= 0.0 && n.storedJoules() <= n.capacityJoules() + 1e-9);
        }
        assertTrue(out <= in * 0.85 * 0.90 + 1e-6, "saiu " + out + " de " + in);
        assertEquals(0.85 * in - out / 0.90, n.storedJoules(), 1e-6);
    }

    @Test
    void storageNodeFullAndPortModes() {
        BatteryStorageNode full = node(SPEC.capacityJoules(), PortMode.BIDIRECTIONAL);
        assertEquals(0.0, full.demandPowerWatts());
        assertEquals(0.0, full.insertEnergy(100.0, false));
        BatteryStorageNode inOnly = node(1.0e5, PortMode.INPUT_ONLY);
        assertEquals(0.0, inOnly.maxOutputPowerWatts());
        assertEquals(0.0, inOnly.extractEnergy(10.0, false));
        BatteryStorageNode outOnly = node(1.0e5, PortMode.OUTPUT_ONLY);
        assertEquals(0.0, outOnly.demandPowerWatts());
        assertEquals(0.0, outOnly.insertEnergy(10.0, false));
        BatteryStorageNode n = node(1.0e5, PortMode.BIDIRECTIONAL);
        double e0 = n.storedJoules();
        n.tick();
        assertEquals(e0 * Math.exp(-2.0e-7 * 0.05), n.storedJoules(), 1e-9);
        assertEquals(SPEC.capacityJoules(), n.capacityJoules(), 1e-9);
    }

    // ---------- acoplamento com a rede eletrica (Modulo 17) ----------

    @Test
    void batteryFeedsANetworkAndTheEnergyAccountsBalance() {
        ElectricalNetwork net = new ElectricalNetwork(100);
        int bat = net.addNode(ElectricalNodeSpec.source(Battery.sourceModel(SPEC, half())));
        int load = net.addNode(ElectricalNodeSpec.load(ElectricalLoad.constantPower(1000.0)));
        net.connect(bat, load, new CableSpec(0.02, 500.0));
        BatteryState s = half();
        double storedStart = s.storedJoules();
        double lastSoc = 1.0;
        double deliveredEmfEnergy = 0, loadEnergy = 0, lossEnergy = 0;
        for (int i = 0; i < 300; i++) {
            net.setSource(bat, Battery.sourceModel(SPEC, s));
            net.solve();
            NodeElectricalState st = net.state(bat);
            double iDischarge = st.sourceCurrentAmperes();
            double emfPower = st.sourcePowerWatts();
            double extraHeat = iDischarge * iDischarge * SPEC.internalResistanceOhms();
            BatteryStep step = Battery.step(SPEC, s, emfPower, PortMode.BIDIRECTIONAL, 1.0, AMB, extraHeat, false);
            assertEquals(BatteryLimit.NONE, step.limit());
            s = step.newState();
            double soc = Battery.stateOfCharge(SPEC, s);
            assertTrue(soc < lastSoc || i == 0);
            lastSoc = soc;
            deliveredEmfEnergy += emfPower;
            loadEnergy += net.state(load).loadPowerWatts();
            lossEnergy += net.report(bat).cableLossWatts() + net.report(bat).sourceLossWatts();
        }
        assertEquals(storedStart - s.storedJoules(), deliveredEmfEnergy / 0.90, 1e-6 * storedStart);
        assertEquals(deliveredEmfEnergy, loadEnergy + lossEnergy, 1e-6 * deliveredEmfEnergy); // rede conserva
        assertTrue(Battery.openCircuitVoltage(SPEC, Battery.stateOfCharge(SPEC, s)) < Battery.openCircuitVoltage(SPEC, 0.5));
        assertTrue(s.temperatureKelvin() > AMB); // aqueceu (perdas quimicas + resistencia interna)
    }

    @Test
    void aChargerWithHigherVoltageChargesTheBatteryThroughTheNetwork() {
        ElectricalNetwork net = new ElectricalNetwork(100);
        int charger = net.addNode(ElectricalNodeSpec.source(new SourceModel(14.0, 0.1)));
        int bat = net.addNode(ElectricalNodeSpec.source(Battery.sourceModel(SPEC, half())));
        net.connect(charger, bat, new CableSpec(0.05, 500.0));
        BatteryState s = half();
        for (int i = 0; i < 100; i++) {
            net.setSource(bat, Battery.sourceModel(SPEC, s));
            net.solve();
            NodeElectricalState st = net.state(bat);
            assertTrue(st.sourceCurrentAmperes() < 0.0, "a bateria deve absorver corrente");
            double heat = st.sourceCurrentAmperes() * st.sourceCurrentAmperes() * SPEC.internalResistanceOhms();
            BatteryStep step = Battery.step(SPEC, s, st.sourcePowerWatts(), PortMode.BIDIRECTIONAL, 1.0, AMB, heat, false);
            assertTrue(step.acceptedPowerWatts() <= 0.0);
            s = step.newState();
        }
        assertTrue(s.storedJoules() > half().storedJoules());
    }

    // ---------- persistencia ----------

    @Test
    void persistedStateIsValidated() throws Exception {
        BatteryState ok = BatteryState.fromStored(1.0e5, 300.0, 0.9, 1e6, SPEC);
        assertEquals(0.9, ok.health());
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(-1.0, 300.0, 0.9, 0, SPEC));
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(1.0e5, 0.0, 0.9, 0, SPEC));
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(1.0e5, 300.0, 1.5, 0, SPEC));
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(1.0e5, 300.0, 0.0, 0, SPEC));
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(Double.NaN, 300.0, 0.9, 0, SPEC));
        assertThrows(DataCorruptionException.class, () -> BatteryState.fromStored(SPEC.capacityJoules(), 300.0, 0.5, 0, SPEC)); // acima da capacidade util
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new TemperatureWindow(300, 290, 310, 320));
        assertThrows(IllegalArgumentException.class, () -> new BatterySpec(0, 1, 1, 0.9, 0.9, 12, 0.1, 0, 1, 1, SPEC.window(), 0, 0.7));
        assertThrows(IllegalArgumentException.class, () -> new BatterySpec(1, 1, 1, 1.1, 0.9, 12, 0.1, 0, 1, 1, SPEC.window(), 0, 0.7));
        assertThrows(IllegalArgumentException.class, () -> new BatterySpec(1, 1, 1, 0.9, 0.9, 12, 0.1, 0, 1, 1, SPEC.window(), 0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> Battery.step(SPEC, half(), Double.NaN, PortMode.BIDIRECTIONAL, 1.0, AMB, 0.0));
        assertThrows(IllegalArgumentException.class, () -> Battery.step(SPEC, half(), 1.0, PortMode.BIDIRECTIONAL, 0.0, AMB, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new BatteryState(1.0, 300.0, 0.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new BatteryStorageNode(null, SPEC, half(), PortMode.BIDIRECTIONAL, 0.05, AMB));
    }
}
