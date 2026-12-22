package com.mechanica.physics.propulsion;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.steam.SteamMath;
import com.mechanica.thermal.steam.SteamNozzle;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.VesselSpec;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class PropulsionTest {
    private static final double RHO = AirState.SEA_LEVEL_DENSITY;
    private static final AirState AIR = new AirState(RHO, new Vector3d());
    /** Helice de 3 m, 3 pas, passo 2 m. */
    private static final Propeller PROP = new Propeller(new PropellerSpec(3, 2, 3, 0.2, 8, 1800));

    private static double rpm(double v) {
        return Rotation.rpmToRadPerSecond(v);
    }

    private static RigidBody body(double mass) {
        return new RigidBody(MassProperties.box(mass, new Vector3d(), 3, 2, 3), BodyState.atRest(new Vector3d(0, 100, 0)));
    }

    // ---------- helice ----------

    @Test
    void efficiencyNeverExceedsTheIdealAndPeaksInTheMiddle() {
        double best = 0;
        double bestAdvance = 0;
        for (double v = 0; v <= 60; v += 0.5) {
            PropellerState s = PROP.at(rpm(1200), v, RHO);
            if (s.thrustNewtons() <= 0) {
                continue;
            }
            double k = s.thrustNewtons() / (2 * RHO * PROP.spec().diskAreaM2());
            double induced = -v / 2 + Math.sqrt(v * v / 4 + k);
            assertTrue(s.efficiency() <= v / (v + induced) + 1e-12); // Froude
            assertEquals(s.shaftWatts(), s.shaftTorqueNm() * rpm(1200), 1e-6);
            if (s.efficiency() > best) {
                best = s.efficiency();
                bestAdvance = s.advanceRatio();
            }
        }
        assertTrue(best > 0.6 && best < 0.9, "" + best);
        assertTrue(bestAdvance > 0.2 && bestAdvance < 0.73);
    }

    @Test
    void thrustFollowsSpeedSizeAndAir() {
        double t = PROP.at(rpm(600), 0, RHO).thrustNewtons();
        assertEquals(4 * t, PROP.at(rpm(1200), 0, RHO).thrustNewtons(), 1e-6 * t);
        assertEquals(8 * PROP.at(rpm(600), 0, RHO).shaftWatts(), PROP.at(rpm(1200), 0, RHO).shaftWatts(), 1e-3);
        assertEquals(0.5 * t, PROP.at(rpm(600), 0, 0.5 * RHO).thrustNewtons(), 1e-6 * t);
        assertEquals(0, PROP.at(rpm(600), 0, 0).thrustNewtons(), 0); // vacuo
        assertEquals(0, PROP.at(0, 30, RHO).thrustNewtons(), 0);
        // para a mesma potencia, um disco maior empurra mais
        Propeller big = new Propeller(new PropellerSpec(9, 6, 3, 0.6, 500, 600));
        assertTrue(big.staticThrust(50_000, RHO) > 1.8 * PROP.staticThrust(50_000, RHO));
        // e nunca mais que o ideal: T³ = 2 rho A P²
        double ideal = Math.cbrt(2 * RHO * PROP.spec().diskAreaM2() * 50_000.0 * 50_000.0);
        double real = PROP.staticThrust(50_000, RHO);
        assertTrue(real < ideal && real > 0.6 * ideal, real + " de " + ideal);
        assertTrue(AirState.still(300, 1).density() < RHO);
    }

    @Test
    void reverseSpinPushesBackwardsAndFastFlightWindmills() {
        PropellerState forward = PROP.at(rpm(900), 0, RHO);
        PropellerState reverse = PROP.at(-rpm(900), 0, RHO);
        assertEquals(-0.7 * forward.thrustNewtons(), reverse.thrustNewtons(), 1e-6 * forward.thrustNewtons());
        assertTrue(reverse.shaftWatts() > 0);
        PropellerState dive = PROP.at(rpm(600), 45, RHO);
        assertEquals(PropellerState.Regime.WINDMILL, dive.regime());
        assertTrue(dive.thrustNewtons() < 0); // freia
        assertTrue(dive.shaftWatts() < 0); // e gira o motor
        assertTrue(-dive.shaftWatts() < -dive.usefulWatts()); // sem devolver mais do que tirou do movimento
        assertEquals(PropellerState.Regime.OVERSPEED, PROP.at(rpm(2000), 0, RHO).regime());
    }

    @Test
    void energyIsNeverCreatedInAnyCondition() {
        for (double w = -200; w <= 200; w += 7) {
            for (double v = -60; v <= 60; v += 3) {
                PropellerState s = PROP.at(w, v, RHO);
                // eixo >= trabalho no veiculo: o resto fica no ar
                assertTrue(s.shaftWatts() >= s.thrustNewtons() * v - 1e-6, w + " rad/s, " + v + " m/s");
                assertTrue(Double.isFinite(s.shaftTorqueNm()));
            }
        }
    }

    // ---------- no corpo ----------

    @Test
    void aRotorLiftsWhenThrustBeatsWeight() {
        double weight = 300 * Constants.STANDARD_GRAVITY;
        for (double factor : new double[] {0.9, 1.1}) {
            RigidBody b = body(300);
            // rotacao que da factor × peso
            double n = Math.sqrt(factor * weight / PROP.at(Rotation.TWO_PI, 0, RHO).thrustNewtons());
            RotorMount up = new RotorMount(PROP, new Vector3d(0, 1, 0), new Vector3d(0, 3, 0));
            for (int i = 0; i < 20; i++) {
                b.applyGravity(1);
                up.apply(b, n * Rotation.TWO_PI, 0, AIR);
                b.step(0.05);
            }
            assertEquals(factor > 1, b.velocity().y() > 0);
            assertTrue(Math.abs(b.velocity().x()) < 1e-9);
        }
    }

    @Test
    void motorReactionSpinsTheBodyAndCounterRotationCancelsIt() {
        RigidBody single = body(300);
        RigidBody twin = body(300);
        double w = rpm(600);
        double q = PROP.at(w, 0, RHO).shaftTorqueNm();
        RotorMount a = new RotorMount(PROP, new Vector3d(0, 1, 0), new Vector3d(0, 1, 0));
        RotorMount c = new RotorMount(PROP, new Vector3d(0, -1, 0), new Vector3d(0, -1, 0));
        a.apply(single, w, q, AIR);
        a.apply(twin, w, q, AIR);
        c.apply(twin, w, q, AIR); // eixo oposto, mesma rotacao em torno dele: gira ao contrario
        single.step(0.05);
        twin.step(0.05);
        assertTrue(single.angularVelocity().y() < -1e-3);
        assertEquals(0, twin.angularVelocity().length(), 1e-12);
    }

    @Test
    void aSpinningRotorResistsTiltingByPrecession() {
        RigidBody b = new RigidBody(MassProperties.box(300, new Vector3d(), 3, 2, 3), new BodyState(new Vector3d(), new Quaterniond(),
                new Vector3d(), new Vector3d(0.5, 0, 0)));
        new RotorMount(PROP, new Vector3d(), new Vector3d(0, 1, 0)).apply(b, rpm(1200), 0, new AirState(0, new Vector3d()));
        b.step(0.01);
        // H em +Y, giro em +X: -Omega x H = -Z
        assertTrue(b.angularVelocity().z() < -1e-3);
        assertEquals(0.5, b.angularVelocity().x(), 1e-3);
    }

    @Test
    void windCountsAsAirspeed() {
        RigidBody b = body(300);
        RotorMount m = new RotorMount(PROP, new Vector3d(), new Vector3d(1, 0, 0));
        assertEquals(0, m.airspeed(b, AIR), 0);
        assertEquals(12, m.airspeed(b, new AirState(RHO, new Vector3d(-12, 5, 0))), 1e-12);
    }

    /** Motor -> rede mecanica -> helice -> veiculo, ate a velocidade de equilibrio. */
    @Test
    void motorPropellerAndVehicleReachASteadySpeed() {
        TorqueSource engine = new TorqueSource(800, rpm(2400), 400, 0.9, 60_000);
        MechanicalNetwork shaft = new MechanicalNetwork(4);
        int motor = shaft.addNode(NodeSpec.source(engine, 60_000, 1).withInertia(1));
        int prop = shaft.addNode(NodeSpec.load(PROP.load(0, 0, RHO)).withInertia(PROP.spec().inertiaKgM2()));
        shaft.connect(motor, prop, 1);
        RigidBody b = body(800);
        RotorMount mount = new RotorMount(PROP, new Vector3d(), new Vector3d(1, 0, 0));
        double work = 0;
        double drag = 0;
        double omega = 0;
        for (int i = 0; i < 6000; i++) {
            double v = b.velocity().x();
            shaft.setLoad(prop, PROP.load(omega, mount.airspeed(b, AIR), RHO));
            shaft.advance(0.05);
            omega = shaft.state(prop).omega();
            PropellerState s = mount.apply(b, omega, 0, AIR);
            b.applyCentralForce(new Vector3d(-0.5 * RHO * 2 * v * Math.abs(v), 0, 0)); // arrasto, area 2 m²
            b.step(0.05);
            work += s.shaftWatts() * 0.05;
            drag += 0.5 * RHO * 2 * v * v * Math.abs(v) * 0.05;
        }
        double v = b.velocity().x();
        assertTrue(v > 15 && v < 60, "" + v);
        PropellerState end = PROP.at(omega, v, RHO);
        assertEquals(RHO * v * v, end.thrustNewtons(), 0.01 * end.thrustNewtons()); // empuxo = arrasto
        assertTrue(end.shaftWatts() <= 0.9 * 60_000 + 1);
        assertTrue(b.kineticEnergy() + drag <= work); // o que falta ficou no ar
        assertTrue(end.efficiency() > 0.5);
    }

    // ---------- jato, roda e regulador ----------

    @Test
    void steamJetConvertsEnthalpyIntoThrust() {
        VesselSpec spec = new VesselSpec(1, 0.8, 0.2, 1.2e6, 1e-3, 2e6);
        SteamVessel b = SteamVessel.filled(spec, 600, SteamMath.saturationTemperature(1e6));
        SteamNozzle nozzle = new SteamNozzle(1e-4, 0.9);
        double mass = b.massKg();
        double energy = b.energyJoules();
        SteamNozzle.Jet j = nozzle.fire(b, Constants.STANDARD_ATMOSPHERE, 1, 1);
        assertTrue(j.exhaustSpeed() > 600 && j.exhaustSpeed() < 1000, "" + j.exhaustSpeed());
        assertEquals(j.exhaust().massKg() * j.exhaustSpeed(), j.thrustNewtons(), 1e-9);
        assertEquals(mass, b.massKg() + j.exhaust().massKg(), 1e-9);
        assertEquals(energy, b.energyJoules() + j.exhaust().joules(), 1e-3);
        assertTrue(0.5 * j.exhaustSpeed() * j.exhaustSpeed() < j.exhaust().enthalpyJPerKg());
        // foguete da cerca de 1,3 vezes pressao × area
        assertEquals(1.25 * 1e6 * 1e-4, j.thrustNewtons(), 0.15 * 1e6 * 1e-4);
        SteamVessel cold = SteamVessel.filled(spec, 600, 300);
        assertEquals(0, nozzle.fire(cold, Constants.STANDARD_ATMOSPHERE, 1, 1).thrustNewtons(), 0);
        assertEquals(0, nozzle.fire(b, Constants.STANDARD_ATMOSPHERE, 0, 1).thrustNewtons(), 0);
    }

    @Test
    void wheelsAreLimitedByGripAndNeverCreateEnergy() {
        WheelTraction w = new WheelTraction(0.5, 0.03);
        assertTrue(w.at(100, 0, 10_000, 0.6).driveNewtons() <= 6000);
        assertTrue(w.at(100, 0, 10_000, 0.6).driveNewtons() > 5900); // patinando
        assertEquals(0, w.at(20, 10, 10_000, 0.6).driveNewtons(), 1e-9); // rolando livre
        assertTrue(w.at(0, 10, 10_000, 0.6).driveNewtons() < -5900); // roda travada freia
        assertEquals(0, w.at(100, 0, 0, 0.6).driveNewtons(), 0); // no ar
        for (double o = -50; o <= 50; o += 3) {
            for (double v = -20; v <= 20; v += 1.5) {
                WheelTraction.Contact c = w.at(o, v, 5000, 0.6);
                assertTrue(c.wheelTorqueNm() * o >= c.driveNewtons() * v - 1e-9);
                assertTrue(c.rollingNewtons() * v <= 0);
            }
        }
    }

    @Test
    void governorHoldsSpeedUnderChangingLoad() {
        Governor g = new Governor(4, 1.5, 0);
        double omega = 0;
        double throttle = 0;
        for (int i = 0; i < 4000; i++) {
            double load = i < 2000 ? 100 : 250;
            throttle = g.update(150, omega, 0.05);
            assertTrue(throttle >= 0 && throttle <= 1);
            omega = Math.max(0, omega + 0.05 * (400 * throttle - load) / 10);
            assertTrue(omega < 180, "disparou: " + omega);
            if (i == 1999) {
                assertEquals(150, omega, 0.5);
            }
        }
        assertEquals(150, omega, 0.5);
        assertEquals(250.0 / 400, throttle, 0.01);
        assertEquals(0, g.update(0, omega, 0.05), 0);
        assertEquals(0, g.accumulated(), 0);
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> new PropellerSpec(0, 1, 2, 0.1, 1, 100));
        assertThrows(IllegalArgumentException.class, () -> new PropellerSpec(1, 1, 1, 0.1, 1, 100));
        assertThrows(IllegalArgumentException.class, () -> new PropellerSpec(1, 1, 6, 0.5, 1, 100));
        assertThrows(IllegalArgumentException.class, () -> PROP.at(Double.NaN, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> PROP.at(1, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new RotorMount(PROP, new Vector3d(), new Vector3d()));
        assertThrows(IllegalArgumentException.class, () -> new SteamNozzle(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new WheelTraction(1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Governor(0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new AirState(-1, new Vector3d()));
    }
}
