package com.mechanica.mechanical;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.TorqueSource;
import org.junit.jupiter.api.Test;

class DynamicsTest {
    private static final TorqueSource MOTOR = new TorqueSource(10.0, 100.0, 4.0, 0.9, 1000.0);
    private static final double PIN = 10_000.0;
    private static final double DT = 0.01;

    private static MechanicalNetwork net() {
        return new MechanicalNetwork(10_000);
    }

    private static void run(MechanicalNetwork n, int steps, double dt) {
        for (int i = 0; i < steps; i++) n.advance(dt);
    }

    // ---------- desligar ----------

    /** Motor de 20 kg·m² com {@code shafts} eixos, a 30 rad/s, desligado: quantos segundos ate parar. */
    private static double secondsToStop(int shafts, IdleBrake brake) {
        MechanicalNetwork n = net();
        n.setIdleBrake(brake);
        int engine = n.addNode(NodeSpec.source(MOTOR, 0.0, 1).withInertia(20.0).withFriction(new Friction(5.0, 0.1)));
        int last = engine;
        for (int i = 0; i < shafts; i++) {
            int s = n.addNode(NodeSpec.passive().withInertia(2.0).withFriction(new Friction(1.0, 0.02)));
            n.connect(last, s, 1.0);
            n.setSpeed(s, 30.0);
            last = s;
        }
        n.setSpeed(engine, 30.0);
        int ticks = 0;
        do {
            n.advance(0.05);
            ticks++;
        } while (n.state(last).omega() != 0.0 && ticks < 100_000);
        return ticks * 0.05;
    }

    @Test
    void anEngineSwitchedOffStopsInSecondsWhateverIsAttached() {
        assertTrue(secondsToStop(5, null) > 45.0, "so com o atrito levava " + secondsToStop(5, null) + " s");
        for (int shafts : new int[] {0, 5, 200}) {
            double t = secondsToStop(shafts, IdleBrake.STANDARD);
            assertTrue(t > 1.0 && t < 3.0, shafts + " eixos: " + t + " s");
        }
    }

    /** O freio nao pesa em quem trabalha, espera as falhas curtas, e um motor ligado segura a linha mesmo com outro desligado. */
    @Test
    void theBrakeLeavesRunningLinesAlone() {
        double[] speed = new double[2];
        for (int i = 0; i < 2; i++) {
            MechanicalNetwork n = net();
            n.setIdleBrake(i == 0 ? null : IdleBrake.STANDARD);
            int on = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
            int off = n.addNode(NodeSpec.source(MOTOR, 0.0, 1).withInertia(0.5).withFriction(new Friction(0.5, 0.01)));
            n.connect(on, off, 1.0);
            run(n, 2000, 0.05);
            n.setInputPower(on, 0.0);
            run(n, 3, 0.05);
            n.setInputPower(on, PIN);
            n.advance(0.05);
            speed[i] = n.state(on).omega();
        }
        assertEquals(speed[0], speed[1], 1e-9);
        assertTrue(speed[1] > 10.0, "a " + speed[1]);
    }

    // ---------- partida, regime, parada ----------

    @Test
    void spinUpFollowsTheExponentialOfTheLinearModel() {
        // J = 0,5 ; T0 = 10 ; w_vazio = 100 ; b = 0,1  =>  tau = J / (T0/w_vazio + b) = 2,5 s ; w_ss = 50
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, 1.0);
        run(n, 250, DT); // t = 2,5 s
        assertEquals(50.0 * (1 - Math.exp(-1.0)), n.state(m).omega(), 1e-6);
        assertEquals(n.state(m).omega(), n.state(l).omega(), 1e-12);
        run(n, 10_000, DT); // 102,5 s: regime
        assertEquals(50.0, n.state(l).omega(), 1e-6);
        assertEquals(ClusterStatus.OVERLOAD, n.state(m).status()); // T = 5 > 4 nominal em regime
    }

    @Test
    void settledClustersCostNothing() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.05, 0)));
        n.connect(m, l, 1.0);
        run(n, 20_000, DT);
        long steps = n.clusterStepCount();
        assertEquals(0, n.advance(DT));
        run(n, 1000, DT);
        assertEquals(steps, n.clusterStepCount());
    }

    @Test
    void coulombFrictionStopsTheFlywheelExactlyAndKeepsItStopped() {
        // J = 2, Coulomb 0,5 N·m => desaceleracao 0,25 rad/s²; de 10 rad/s para em 40 s
        MechanicalNetwork n = net();
        int f = n.addNode(NodeSpec.passive().withInertia(2.0).withFriction(new Friction(0.5, 0.0)));
        n.setSpeed(f, 10.0);
        run(n, 2000, DT);
        assertEquals(5.0, n.state(f).omega(), 1e-9);
        run(n, 1990, DT); // t = 39,9 s
        assertEquals(10.0 - 0.25 * 39.9, n.state(f).omega(), 1e-9);
        assertTrue(n.state(f).omega() > 0.0);
        run(n, 20, DT);
        assertEquals(0.0, n.state(f).omega());
        long steps = n.clusterStepCount();
        run(n, 100, DT);
        assertEquals(0.0, n.state(f).omega());
        assertEquals(steps, n.clusterStepCount()); // parado: nao integra mais
    }

    @Test
    void viscousCoastingDecaysExponentially() {
        // J = 2, b = 0,5: tau = 4 s ; w(t) = w0 e^{-t/4}
        MechanicalNetwork n = net();
        int f = n.addNode(NodeSpec.passive().withInertia(2.0).withFriction(new Friction(0.0, 0.5)));
        n.setSpeed(f, 10.0);
        double prevKe = Double.MAX_VALUE;
        for (int i = 0; i < 400; i++) {
            n.advance(DT);
            double ke = n.totalKineticEnergy();
            assertTrue(ke < prevKe);
            prevKe = ke;
        }
        assertEquals(10.0 * Math.exp(-1.0), n.state(f).omega(), 1e-6);
    }

    @Test
    void frictionlessFlywheelKeepsItsSpeedForever() {
        MechanicalNetwork n = net();
        int f = n.addNode(NodeSpec.passive().withInertia(1.0));
        n.setSpeed(f, 5.0);
        run(n, 1000, DT);
        assertEquals(5.0, n.state(f).omega(), 0.0);
        assertEquals(0, n.advance(DT));
        assertEquals(12.5, n.totalKineticEnergy(), 1e-12);
    }

    @Test
    void poweringOffTheMotorCoastsDown() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(2.0));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.05, 0)));
        n.connect(m, l, 1.0);
        n.solve(); // regime: 10 / (0,05 + 0,1) = 66,667
        double w0 = n.state(m).omega();
        assertEquals(66.6667, w0, 1e-3);
        n.setInputPower(m, 0.0);
        run(n, 400, DT); // tau = J / b = 40 s (sem fonte); 4 s => exp(-0,1)
        assertEquals(w0 * Math.exp(-4.0 / 40.0), n.state(m).omega(), 1e-4);
        assertEquals(ClusterStatus.UNPOWERED, n.state(m).status());
    }

    // ---------- inercia refletida, cargas variaveis ----------

    @Test
    void reflectedInertiaSetsTheTimeConstant() {
        // J_ef = 0,2 + 0,5² · 3 = 0,95 ; sem carga: tau = J_ef / (T0/w_vazio) = 9,5 s ; w(t) = 100 (1 - e^{-t/9,5})
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.2));
        int l = n.addNode(NodeSpec.passive().withInertia(3.0));
        n.connect(m, l, Gearing.reducer(2.0));
        run(n, 950, DT);
        double expected = 100.0 * (1 - Math.exp(-1.0));
        assertEquals(expected, n.state(m).omega(), 1e-5);
        assertEquals(0.5 * expected, n.state(l).omega(), 1e-5);
        double ke = 0.5 * 0.2 * Math.pow(n.state(m).omega(), 2) + 0.5 * 3.0 * Math.pow(n.state(l).omega(), 2);
        assertEquals(ke, n.totalKineticEnergy(), 1e-9);
    }

    @Test
    void loadChangeMovesTheSystemToTheNewEquilibriumWithoutJumps() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, 1.0);
        run(n, 6000, DT); // 60 s: w = 50
        assertEquals(50.0, n.state(m).omega(), 1e-6);
        n.setLoad(l, new LoadProfile(0, 0.4, 0)); // carga 4x: novo regime 10 / 0,5 = 20
        double prev = 50.0;
        for (int i = 0; i < 12_000; i++) {
            n.advance(DT);
            double w = n.state(m).omega();
            assertTrue(w <= prev + 1e-12, "velocidade nao pode subir quando a carga aumenta");
            prev = w;
        }
        assertEquals(20.0, n.state(m).omega(), 1e-6);
        assertEquals(ClusterStatus.OVERLOAD, n.state(m).status()); // T = 8 N·m > 4
        assertEquals(8.0, n.state(m).shaftTorque(), 1e-5);
    }

    @Test
    void movingLoadThatCannotBeStartedStopsTheMotor() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, 1.0);
        run(n, 2000, DT);
        n.setLoad(l, new LoadProfile(12.0, 0, 0)); // acima do torque de partida (10)
        run(n, 4000, DT);
        assertEquals(0.0, n.state(m).omega());
        assertEquals(ClusterStatus.STALLED, n.state(m).status());
    }

    // ---------- embreagem e conservacao de momento angular ----------

    @Test
    void clutchEngagementConservesAngularMomentumAndDissipatesEnergy() {
        MechanicalNetwork n = net();
        int a = n.addNode(NodeSpec.passive().withInertia(1.0));
        int b = n.addNode(NodeSpec.passive().withInertia(3.0));
        n.connect(a, b, 1.0);
        n.setEngaged(a, b, false);
        n.setSpeed(a, 10.0);
        n.advance(DT);
        assertEquals(10.0, n.state(a).omega(), 0.0);
        assertEquals(0.0, n.state(b).omega(), 0.0);
        double keBefore = n.totalKineticEnergy();
        n.setEngaged(a, b, true);
        n.advance(DT);
        assertEquals(2.5, n.state(a).omega(), 1e-12); // L = 1 x 10 = (1 + 3) x w
        assertEquals(2.5, n.state(b).omega(), 1e-12);
        assertEquals(0.5 * 4.0 * 6.25, n.totalKineticEnergy(), 1e-12);
        assertTrue(n.totalKineticEnergy() < keBefore); // a diferenca foi dissipada no escorregamento
        assertEquals(keBefore * 3.0 / 4.0, keBefore - n.totalKineticEnergy(), 1e-9); // 1/2 J1 w² · J2/(J1+J2)
    }

    @Test
    void clutchThroughAReducerConservesReflectedMomentum() {
        MechanicalNetwork n = net();
        int a = n.addNode(NodeSpec.passive().withInertia(1.0));
        int b = n.addNode(NodeSpec.passive().withInertia(2.0));
        n.connect(a, b, Gearing.reducer(2.0)); // rho_b = 0,5
        n.setEngaged(a, b, false);
        n.setSpeed(a, 10.0);
        n.advance(DT);
        n.setEngaged(a, b, true);
        n.advance(DT);
        double wa = n.state(a).omega();
        double wb = n.state(b).omega();
        assertEquals(10.0 / 1.5, wa, 1e-12); // J_ef = 1 + 0,25 x 2 = 1,5
        assertEquals(0.5 * wa, wb, 1e-12);
        assertEquals(1.0 * 10.0, 1.0 * wa + 0.5 * 2.0 * wb, 1e-12); // L refletido conservado
    }

    @Test
    void splittingAClusterKeepsEachPartsSpeed() {
        MechanicalNetwork n = net();
        int a = n.addNode(NodeSpec.passive().withInertia(1.0));
        int b = n.addNode(NodeSpec.passive().withInertia(3.0));
        n.connect(a, b, 1.0);
        n.setSpeed(a, 4.0);
        n.advance(DT); // projecao: (1 x 4) / 4 = 1 rad/s nos dois
        assertEquals(1.0, n.state(b).omega(), 1e-12);
        n.setEngaged(a, b, false);
        n.advance(DT);
        assertEquals(1.0, n.state(a).omega(), 1e-12);
        assertEquals(1.0, n.state(b).omega(), 1e-12);
    }

    // ---------- perdas de transmissao ----------

    @Test
    void transmissionLossesMatchTheClosedForm() {
        // reducer 2:1 (rho = 0,5), eta = 0,9, b = 0,1: w = T0 / (rho² b / eta + T0/w_vazio) = 10 / (0,025/0,9 + 0,1)
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.1, 0)));
        n.connect(m, l, Gearing.reducer(2.0), 0.9);
        n.solve();
        double w = 10.0 / (0.025 / 0.9 + 0.1);
        assertEquals(w, n.state(m).omega(), 1e-9);
        double pMotor = n.state(m).powerWatts();
        double pLoad = n.state(l).powerWatts();
        assertEquals(-0.9 * pMotor, pLoad, 1e-9);                    // a carga recebe eta x P
        assertEquals(pMotor + pLoad, n.state(l).lossWatts(), 1e-9);   // balanco: o resto e perda
        assertTrue(n.state(l).lossWatts() > 0.0);
    }

    @Test
    void efficienciesMultiplyAlongAChain() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
        int g1 = n.addNode(NodeSpec.passive());
        int g2 = n.addNode(NodeSpec.passive());
        int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.05, 0)));
        n.connect(m, g1, 1.0, 0.95);
        n.connect(g1, g2, 1.0, 0.95);
        n.connect(g2, l, 1.0, 0.95);
        n.solve();
        double eta = 0.95 * 0.95 * 0.95;
        assertEquals(-eta * n.state(m).powerWatts(), n.state(l).powerWatts(), 1e-9);
        double losses = n.state(g1).lossWatts() + n.state(g2).lossWatts() + n.state(l).lossWatts();
        assertEquals(n.state(m).powerWatts() + n.state(l).powerWatts(), losses, 1e-9);
    }

    @Test
    void conservationAndKinematicsHoldForDifferentTransmissionRatios() {
        double[] ratios = {0.25, 0.5, 1.0, 2.0, 4.0, -0.5, -2.0};
        for (double k : ratios) {
            for (double eta : new double[] {1.0, 0.92}) {
                MechanicalNetwork n = net();
                int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
                int l = n.addNode(NodeSpec.load(new LoadProfile(0.3, 0.02, 0.0005)));
                n.connect(m, l, k, eta);
                n.solve();
                String ctx = "razao " + k + " eta " + eta;
                ClusterStatus st = n.state(m).status();
                assertTrue(st == ClusterStatus.NORMAL || st == ClusterStatus.OVERLOAD, ctx + " status " + st);
                assertEquals(k * n.state(m).omega(), n.state(l).omega(), 1e-9, ctx);
                double pm = n.state(m).powerWatts();
                double pl = n.state(l).powerWatts();
                assertTrue(pm > 0 && pl < 0, ctx);
                assertEquals(-eta * pm, pl, 1e-6 * Math.max(1, pm), ctx);
                assertEquals(pm + pl, n.state(l).lossWatts(), 1e-6 * Math.max(1, pm), ctx);
                // torque na carga = torque do motor x |razao|^-1 x eta (multiplicacao de torque)
                assertEquals(Math.abs(n.state(m).shaftTorque() * eta / k), Math.abs(n.state(l).shaftTorque()),
                        1e-6 * Math.max(1, Math.abs(n.state(l).shaftTorque())), ctx);
            }
        }
    }

    @Test
    void speedAlwaysDropsWhenEfficiencyDrops() {
        double prev = Double.MAX_VALUE;
        for (double eta = 1.0; eta >= 0.5; eta -= 0.05) {
            MechanicalNetwork n = net();
            int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1));
            int l = n.addNode(NodeSpec.load(new LoadProfile(0, 0.2, 0)));
            n.connect(m, l, 1.0, eta);
            n.solve();
            double w = n.state(m).omega();
            assertTrue(w <= prev + 1e-12);
            prev = w;
        }
    }

    // ---------- balanco de energia na dinamica ----------

    @Test
    void kineticEnergyRateEqualsNetPowerMinusLosses() {
        MechanicalNetwork n = net();
        int m = n.addNode(NodeSpec.source(MOTOR, PIN, 1).withInertia(0.5));
        int l = n.addNode(NodeSpec.load(new LoadProfile(0.2, 0.1, 0)).withInertia(0.3));
        n.connect(m, l, Gearing.reducer(2.0), 0.9);
        run(n, 100, DT); // t = 1 s, em plena aceleracao
        double ke0 = n.totalKineticEnergy();
        double power = n.state(m).powerWatts() + n.state(l).powerWatts() - n.state(l).lossWatts() * 0.0;
        double loss = n.state(l).lossWatts();
        double dt = 1.0e-6;
        n.advance(dt);
        double dke = (n.totalKineticEnergy() - ke0) / dt;
        // dE/dt = soma das potencias dos nos - perdas nas ligacoes... com sinais: P_motor + P_carga(<0) e a perda ja
        // esta contida em P_motor + P_carga = perda + dE/dt
        assertEquals(power - loss, dke, 1e-3 * Math.abs(dke));
    }

    @Test
    void rejectsInvalidDynamicInputs() {
        MechanicalNetwork n = net();
        int a = n.addNode(NodeSpec.passive());
        int b = n.addNode(NodeSpec.passive());
        assertThrows(IllegalArgumentException.class, () -> n.advance(-1.0));
        assertThrows(IllegalArgumentException.class, () -> n.advance(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> n.setSpeed(a, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, b, 1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> n.connect(a, b, 1.0, 1.1));
        assertThrows(IllegalArgumentException.class, () -> new Friction(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> NodeSpec.passive().withInertia(-1));
        assertThrows(IllegalArgumentException.class, () -> n.setSpeed(99, 1.0));
    }
}
