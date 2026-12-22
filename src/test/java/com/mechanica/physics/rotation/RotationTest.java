package com.mechanica.physics.rotation;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class RotationTest {
    private static final double TWO_PI = 2 * Math.PI;

    @Test
    void rpmConversionFollowsTheFormula() {
        assertEquals(TWO_PI, Rotation.rpmToRadPerSecond(60.0), 1e-15);
        assertEquals(TWO_PI / 60.0, Rotation.rpmToRadPerSecond(1.0), 1e-16);
        assertEquals(0.0, Rotation.rpmToRadPerSecond(0.0));
        assertEquals(-Math.PI, Rotation.rpmToRadPerSecond(-30.0), 1e-15);
        assertEquals(60.0, Rotation.radPerSecondToRpm(TWO_PI), 1e-12);
    }

    @Test
    void roundTripKeepsRelativePrecision() {
        for (double rpm = -5000; rpm <= 5000; rpm += 12.3456789) {
            double back = Rotation.radPerSecondToRpm(Rotation.rpmToRadPerSecond(rpm));
            assertTrue(Math.abs(back - rpm) <= 1e-12 * Math.max(1.0, Math.abs(rpm)), rpm + " -> " + back);
        }
    }

    @Test
    void senseAndReversal() {
        assertEquals(RotationSense.POSITIVE, RotationSense.of(0.1));
        assertEquals(RotationSense.NEGATIVE, RotationSense.of(-0.1));
        assertEquals(RotationSense.STOPPED, RotationSense.of(0.0));
        assertEquals(RotationSense.NEGATIVE, RotationSense.POSITIVE.reversed());
        assertEquals(RotationSense.STOPPED, RotationSense.STOPPED.reversed());
        ShaftState s = ShaftState.ofRpm(1.0, 120).reversed();
        assertEquals(-120.0, s.rpm(), 1e-9);
        assertEquals(RotationSense.NEGATIVE, s.sense());
        assertEquals(1.0, s.angleRad(), 1e-15); // inverter nao muda a fase
        assertEquals(120.0, s.reversed().rpm(), 1e-9);
    }

    @Test
    void angleIsAlwaysWrapped() {
        assertEquals(0.0, Rotation.wrapAngle(TWO_PI), 1e-12);
        assertEquals(TWO_PI - 1.0, Rotation.wrapAngle(-1.0), 1e-12);
        assertEquals(1.0, Rotation.wrapAngle(1.0 + 10 * TWO_PI), 1e-9);
        for (double a = -100; a < 100; a += 0.37) {
            double w = Rotation.wrapAngle(a);
            assertTrue(w >= 0.0 && w < TWO_PI, "angulo " + a + " -> " + w);
        }
        assertTrue(Rotation.wrapAngle(-1e-20) < TWO_PI);
    }

    @Test
    void constantAccelerationIsExactAndStepSizeIndependent() {
        ShaftState one = ShaftState.STOPPED_AT_ZERO.advance(2.0, 3.0); // theta = 1/2 * 2 * 9 = 9 rad
        assertEquals(6.0, one.omega(), 1e-15);
        assertEquals(Rotation.wrapAngle(9.0), one.angleRad(), 1e-12);
        ShaftState many = ShaftState.STOPPED_AT_ZERO;
        for (int i = 0; i < 3000; i++) {
            many = many.advance(2.0, 0.001);
        }
        assertEquals(one.omega(), many.omega(), 1e-9);
        assertEquals(one.angleRad(), many.angleRad(), 1e-9);
    }

    @Test
    void negativeSpeedWrapsBackwards() {
        ShaftState s = new ShaftState(0.0, -1.0).advance(0.0, 1.0);
        assertEquals(TWO_PI - 1.0, s.angleRad(), 1e-12);
    }

    @Test
    void longSimulationKeepsPhasePrecision() {
        // 1000 RPM por 50 000 s em passos de 0,05 s (1 000 000 passos): 833 333,333... voltas => fase 1/3
        double omega = Rotation.rpmToRadPerSecond(1000.0);
        ShaftState s = new ShaftState(0.0, omega);
        for (int i = 0; i < 1_000_000; i++) {
            s = s.advance(0.0, 0.05);
        }
        double fraction = s.angleRad() / TWO_PI;
        assertEquals(1.0 / 3.0, fraction, 1e-8, "fase fracionaria: " + fraction);
        assertEquals(omega, s.omega(), 0.0);
    }

    @Test
    void speedLimitsClampPerDirection() {
        SpeedLimits sym = SpeedLimits.symmetric(100.0);
        double max = Rotation.rpmToRadPerSecond(100.0);
        assertEquals(max, sym.enforce(1e6).omega(), 1e-12);
        assertTrue(sym.enforce(1e6).limited());
        assertEquals(-max, sym.enforce(-1e6).omega(), 1e-12);
        assertFalse(sym.enforce(1.0).limited());
        SpeedLimits oneWay = new SpeedLimits(100.0, 0.0);
        assertEquals(0.0, oneWay.enforce(-5.0).omega());
        assertTrue(oneWay.enforce(-5.0).limited());
        assertEquals(0.5, sym.fractionOfLimit(Rotation.rpmToRadPerSecond(50.0)), 1e-12);
        assertEquals(Double.POSITIVE_INFINITY, oneWay.fractionOfLimit(-1.0));
        assertEquals(0.0, oneWay.fractionOfLimit(0.0));
        assertThrows(IllegalArgumentException.class, () -> new SpeedLimits(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new SpeedLimits(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> sym.enforce(Double.NaN));
    }

    @Test
    void dynamicsRelations() {
        assertEquals(5.0, AngularKinematics.angularAcceleration(10.0, 2.0), 1e-15);
        assertEquals(-5.0, AngularKinematics.angularAcceleration(-10.0, 2.0), 1e-15);
        assertEquals(5.0, AngularKinematics.timeToStop(-100.0, 20.0), 1e-15);
        assertEquals(15.0, AngularKinematics.timeToReverse(100.0, 200.0, 20.0), 1e-15);
        assertEquals(0.5 * 2.0 * 9.0, new ShaftState(0, 3.0).kineticEnergy(2.0), 1e-15);
        assertThrows(IllegalArgumentException.class, () -> AngularKinematics.angularAcceleration(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> AngularKinematics.timeToStop(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ShaftState(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> ShaftState.STOPPED_AT_ZERO.advance(0, -1));
    }

    @Test
    void connectsToVectorAndQuaternionMath() {
        ShaftState s = new ShaftState(Math.PI / 2, 3.0);
        Vector3d w = s.omegaVector(Axis.Y, new Vector3d());
        assertEquals(3.0, w.y, 0.0);
        assertEquals(0.0, w.x + w.z, 0.0);
        Quaterniond q = s.orientation(Axis.X, new Quaterniond());
        Vector3d v = q.transform(new Vector3d(0, 1, 0)); // 90 graus em X leva +Y em +Z
        assertEquals(0.0, v.y, 1e-12);
        assertEquals(1.0, v.z, 1e-12);
    }
}
