package com.mechanica.physics.power;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.rotation.Rotation;
import org.junit.jupiter.api.Test;

class PowerTest {
    /** stall 10 N·m, 100 rad/s a vazio, nominal 4 N·m, rendimento 0,9, 1000 W nominais de entrada. */
    private static final TorqueSource MOTOR = new TorqueSource(10.0, 100.0, 4.0, 0.9, 1000.0);

    @Test
    void powerIsTorqueTimesOmega() {
        assertEquals(100.0 * Rotation.rpmToRadPerSecond(60.0), MechanicalPower.power(100.0, Rotation.rpmToRadPerSecond(60.0)), 1e-12);
        assertEquals(628.3185307, MechanicalPower.power(100.0, Rotation.rpmToRadPerSecond(60.0)), 1e-6);
        assertEquals(-50.0, MechanicalPower.power(-10.0, 5.0));
        assertEquals(100.0, MechanicalPower.torque(500.0, 5.0), 1e-12);
        assertEquals(1000.0, MechanicalPower.energy(100.0, 10.0));
        assertThrows(IllegalArgumentException.class, () -> MechanicalPower.torque(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> MechanicalPower.torque(Double.NaN, 1.0));
    }

    @Test
    void sourceCurveAndNoPowerMeansNoTorque() {
        assertEquals(10.0, MOTOR.curveTorque(0.0));
        assertEquals(10.0, MOTOR.curveTorque(-5.0));
        assertEquals(5.0, MOTOR.curveTorque(50.0), 1e-12);
        assertEquals(0.0, MOTOR.curveTorque(100.0));
        assertEquals(0.0, MOTOR.curveTorque(150.0));
        for (double w = -10; w <= 150; w += 5) {
            assertEquals(0.0, MOTOR.availableTorque(w, 0.0), "sem potencia nao ha torque, omega=" + w);
            assertEquals(0.0, MOTOR.availableTorque(w, -100.0));
        }
        assertEquals(5.0, MOTOR.availableTorque(0.0, 500.0), 1e-12); // meia alimentacao: metade do torque de partida
    }

    @Test
    void mechanicalPowerNeverExceedsEfficiencyTimesInputPower() {
        for (double pin = 0; pin <= 3000; pin += 37) {
            for (double w = 0; w <= 120; w += 0.5) {
                double p = MechanicalPower.power(MOTOR.availableTorque(w, pin), w);
                assertTrue(p <= 0.9 * pin + 1e-9, "P=" + p + " > 0,9 x " + pin + " em omega=" + w);
            }
        }
    }

    @Test
    void linearSourceWithViscousLoadMatchesClosedForm() {
        // T0 (1 - w/wnl) = b w  =>  w = T0 / (b + T0/wnl) = 10 / (0,05 + 0,1) = 66,667
        OperatingPoint op = DriveSolver.solve(MOTOR, new LoadProfile(0, 0.05, 0), 10_000);
        assertEquals(66.6667, op.omega(), 1e-3);
        assertEquals(3.3333, op.torque(), 1e-3);
        assertEquals(op.torque() * op.omega(), op.mechanicalPowerWatts(), 1e-9);
        assertEquals(op.mechanicalPowerWatts() / 0.9, op.inputPowerWatts(), 1e-9);
        assertEquals(OverloadStatus.NORMAL, op.status());
    }

    @Test
    void constantTorqueLoadAndOverload() {
        // T0 (1 - w/wnl) = 4 => w = 60 ; torque 4 = nominal => NORMAL (ratio 1,0)
        OperatingPoint normal = DriveSolver.solve(MOTOR, new LoadProfile(4.0, 0, 0), 10_000);
        assertEquals(60.0, normal.omega(), 1e-6);
        assertEquals(OverloadStatus.NORMAL, normal.status());
        OperatingPoint over = DriveSolver.solve(MOTOR, new LoadProfile(5.0, 0, 0), 10_000);
        assertEquals(50.0, over.omega(), 1e-6);
        assertEquals(1.25, over.overloadRatio(), 1e-9);
        assertEquals(OverloadStatus.OVERLOAD, over.status());
    }

    @Test
    void stalledAndUnpowered() {
        OperatingPoint stalled = DriveSolver.solve(MOTOR, new LoadProfile(12.0, 0, 0), 10_000);
        assertEquals(OverloadStatus.STALLED, stalled.status());
        assertEquals(0.0, stalled.omega());
        assertEquals(0.0, stalled.mechanicalPowerWatts());
        assertTrue(stalled.startMargin() < 1.0);
        OperatingPoint off = DriveSolver.solve(MOTOR, new LoadProfile(1.0, 0, 0), 0.0);
        assertEquals(OverloadStatus.UNPOWERED, off.status());
        assertEquals(0.0, off.mechanicalPowerWatts());
        // alimentacao fraca tambem impede a partida
        assertEquals(OverloadStatus.STALLED, DriveSolver.solve(MOTOR, new LoadProfile(6.0, 0, 0), 500.0).status());
    }

    @Test
    void noLoadRunsAtNoLoadSpeed() {
        OperatingPoint op = DriveSolver.solve(MOTOR, new LoadProfile(0, 0, 0), 10_000);
        assertEquals(100.0, op.omega(), 1e-12);
        assertEquals(0.0, op.torque());
    }

    /** Motor cuja curva plena (pico 1000 W) excede o que a entrada de 500 W sustenta (0,9 x 500 = 450 W). */
    private static final TorqueSource STRONG = new TorqueSource(40.0, 100.0, 10.0, 0.9, 500.0);

    @Test
    void powerLimitedOperationUsesExactlyTheInputPower() {
        // carga de 8 N·m: a curva sozinha daria omega = 80 (640 W), mas so ha 450 W => omega = 450 / 8 = 56,25
        OperatingPoint op = DriveSolver.solve(STRONG, new LoadProfile(8.0, 0, 0), 500.0);
        assertEquals(56.25, op.omega(), 1e-6);
        assertEquals(450.0, op.mechanicalPowerWatts(), 1e-5);
        assertEquals(500.0, op.inputPowerWatts(), 1e-5);
        // com entrada abundante (2000 W) o limite de potencia deixa de atuar e vale a curva plena
        OperatingPoint more = DriveSolver.solve(STRONG, new LoadProfile(8.0, 0, 0), 2000.0);
        assertEquals(80.0, more.omega(), 1e-6);
        assertEquals(640.0, more.mechanicalPowerWatts(), 1e-4);
        // a fraca nao consegue partir a carga: o torque de partida cai com a alimentacao
        assertEquals(OverloadStatus.STALLED, DriveSolver.solve(STRONG, new LoadProfile(8.0, 0, 0), 90.0).status());
        // e a potencia entregue nunca passa de eta x Pin em toda a faixa, tambem para este motor
        for (double pin = 0; pin <= 3000; pin += 41) {
            for (double w = 0; w <= 120; w += 0.5) {
                assertTrue(MechanicalPower.power(STRONG.availableTorque(w, pin), w) <= 0.9 * pin + 1e-9);
            }
        }
    }

    @Test
    void moreInputPowerNeverSlowsTheMachine() {
        LoadProfile load = new LoadProfile(1.0, 0.02, 0.001);
        double prev = -1;
        for (double pin = 10; pin <= 5000; pin += 10) {
            OperatingPoint op = DriveSolver.solve(MOTOR, load, pin);
            assertTrue(op.omega() >= prev - 1e-9, "omega caiu com mais potencia em Pin=" + pin);
            assertTrue(op.mechanicalPowerWatts() <= 0.9 * pin + 1e-6);
            prev = op.omega();
        }
    }

    @Test
    void transmissionConservesPowerWithLossesInBothDirections() {
        Transmission gear = new Transmission(3.0, 0.95);
        double tIn = 10.0, wIn = 30.0;
        Transmission.Output out = gear.apply(tIn, wIn);
        assertEquals(10.0, out.omega(), 1e-12);
        assertEquals(10.0 * 3.0 * 0.95, out.torque(), 1e-12);
        assertEquals(0.95 * tIn * wIn, out.torque() * out.omega(), 1e-9);
        assertEquals(0.05 * tIn * wIn, gear.lossWatts(tIn * wIn), 1e-9);
        // fluxo reverso: |P_saida| = |P_entrada| / eta, ou seja, a carga fornece MAIS do que chega
        Transmission.Output back = gear.apply(-5.0, 30.0);
        double pIn = -5.0 * 30.0;
        assertEquals(pIn / 0.95, back.torque() * back.omega(), 1e-9);
        assertTrue(gear.lossWatts(pIn) > 0.0);
        // razao negativa inverte o sentido sem criar potencia
        Transmission reverser = new Transmission(-1.0, 1.0);
        Transmission.Output r = reverser.apply(8.0, 20.0);
        assertEquals(-20.0, r.omega(), 1e-12);
        assertEquals(-8.0, r.torque(), 1e-12);
        assertEquals(160.0, r.torque() * r.omega(), 1e-9); // mesma potencia, eficiencia 1
        assertThrows(IllegalArgumentException.class, () -> new Transmission(0.0, 0.9));
        assertThrows(IllegalArgumentException.class, () -> new Transmission(2.0, 1.1));
    }

    @Test
    void transmissionLimitsCapTorqueAndPower() {
        TransmissionLimits lim = new TransmissionLimits(50.0, 1000.0);
        assertFalse(lim.limit(30.0, 10.0).limited());
        TransmissionLimits.Limited byTorque = lim.limit(80.0, 1.0);
        assertTrue(byTorque.limited());
        assertEquals(50.0, byTorque.torque(), 1e-12);
        TransmissionLimits.Limited byPower = lim.limit(40.0, 100.0); // 4000 W > 1000 W => 10 N·m
        assertTrue(byPower.limited());
        assertEquals(10.0, byPower.torque(), 1e-12);
        assertEquals(-10.0, lim.limit(-40.0, 100.0).torque(), 1e-12);
        assertEquals(50.0, lim.limit(80.0, 0.0).torque(), 1e-12); // parado: so o limite de torque
        assertThrows(IllegalArgumentException.class, () -> new TransmissionLimits(0, 10));
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new TorqueSource(0, 100, 1, 0.9, 100));
        assertThrows(IllegalArgumentException.class, () -> new TorqueSource(10, 100, 11, 0.9, 100));
        assertThrows(IllegalArgumentException.class, () -> new TorqueSource(10, 100, 5, 0.0, 100));
        assertThrows(IllegalArgumentException.class, () -> new TorqueSource(10, 100, 5, 1.2, 100));
        assertThrows(IllegalArgumentException.class, () -> new LoadProfile(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> MOTOR.availableTorque(Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> DriveSolver.solve(MOTOR, new LoadProfile(1, 0, 0), Double.NaN));
    }
}
