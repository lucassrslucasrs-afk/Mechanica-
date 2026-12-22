package com.mechanica.physics.math;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class AngularMathTest {
    private static final double PI = Math.PI;

    private static double norm(Quaterniond q) {
        return Math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w);
    }

    private static void assertVec(Vector3d expected, Vector3d actual, double tol) {
        assertEquals(expected.x, actual.x, tol);
        assertEquals(expected.y, actual.y, tol);
        assertEquals(expected.z, actual.z, tol);
    }

    @Test
    void worldFrameIntegrationMatchesAnalyticRotation() {
        Quaterniond q0 = new Quaterniond().fromAxisAngleRad(0, 0, 1, PI / 2);
        Quaterniond q = new Quaterniond(q0);
        Vector3d omega = new Vector3d(1, 0, 0); // 1 rad/s em torno de X do mundo
        for (int i = 0; i < 100; i++) {
            AngularMath.integrateOrientationWorld(q, omega, 0.01);
        }
        Quaterniond expected = new Quaterniond().fromAxisAngleRad(1, 0, 0, 1.0).mul(q0);
        assertVec(expected.transform(new Vector3d(1, 2, 3)), q.transform(new Vector3d(1, 2, 3)), 1e-9);
    }

    @Test
    void bodyFrameIntegrationRotatesAboutTheBodyAxis() {
        Quaterniond q0 = new Quaterniond().fromAxisAngleRad(0, 0, 1, PI / 2);
        Quaterniond q = new Quaterniond(q0);
        for (int i = 0; i < 100; i++) {
            AngularMath.integrateOrientationBody(q, new Vector3d(1, 0, 0), 0.01);
        }
        Quaterniond expected = new Quaterniond(q0).mul(new Quaterniond().fromAxisAngleRad(1, 0, 0, 1.0));
        assertVec(expected.transform(new Vector3d(1, 2, 3)), q.transform(new Vector3d(1, 2, 3)), 1e-9);
        // o resultado difere do caso "mundo": a distincao importa
        Quaterniond worldCase = new Quaterniond(q0);
        for (int i = 0; i < 100; i++) AngularMath.integrateOrientationWorld(worldCase, new Vector3d(1, 0, 0), 0.01);
        assertTrue(q.transform(new Vector3d(0, 1, 0)).distance(worldCase.transform(new Vector3d(0, 1, 0))) > 0.1);
    }

    @Test
    void fullRevolutionAtRpmReturnsAndNormIsKept() {
        double omega = 2 * PI; // 60 RPM
        Quaterniond q = new Quaterniond();
        for (int i = 0; i < 100000; i++) {
            AngularMath.integrateOrientationWorld(q, new Vector3d(0, omega, 0), 1e-5);
        }
        assertEquals(1.0, norm(q), 1e-12);
        assertVec(new Vector3d(1, 2, 3), q.transform(new Vector3d(1, 2, 3)), 1e-9);
    }

    @Test
    void angularVelocityRoundTripAndShortestPath() {
        Quaterniond q0 = new Quaterniond().fromAxisAngleRad(0.3, 0.5, 0.8, 0.7).normalize();
        Vector3d omega = new Vector3d(0.4, -1.1, 0.9);
        double dt = 0.2;
        Quaterniond q1 = new Quaterniond(q0);
        AngularMath.integrateOrientationWorld(q1, omega, dt);
        assertVec(omega, AngularMath.angularVelocityBetween(q0, q1, dt, new Vector3d()), 1e-9);
        // -q1 representa a mesma rotacao: mesmo resultado
        Quaterniond neg = new Quaterniond(-q1.x, -q1.y, -q1.z, -q1.w);
        assertVec(omega, AngularMath.angularVelocityBetween(q0, neg, dt, new Vector3d()), 1e-9);
        assertVec(new Vector3d(), AngularMath.angularVelocityBetween(q0, q0, dt, new Vector3d()), 1e-12);
    }

    @Test
    void pointVelocityIsVPlusOmegaCrossR() {
        Vector3d v = AngularMath.pointVelocity(new Vector3d(1, 0, 0), new Vector3d(0, 0, 2), new Vector3d(1, 0, 0), new Vector3d());
        assertVec(new Vector3d(1, 2, 0), v, 1e-15); // omega x r = (0, 2, 0)
    }

    @Test
    void inertiaValidationAndSphere() {
        assertThrows(IllegalArgumentException.class, () -> AngularMath.diagonalInertia(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> AngularMath.diagonalInertia(1, 1, 5)); // viola desigualdade triangular
        assertThrows(IllegalArgumentException.class, () -> AngularMath.diagonalInertia(Double.NaN, 1, 1));
        Matrix3d sphere = AngularMath.solidSphereInertia(10.0, 0.5);
        assertEquals(1.0, sphere.m00(), 1e-15); // 2/5 * 10 * 0.25
        // I identico em qualquer orientacao
        Matrix3d w = AngularMath.inertiaToWorld(sphere, new Quaterniond().fromAxisAngleRad(1, 1, 0, 0.9).normalize(), new Matrix3d());
        assertEquals(1.0, w.m00(), 1e-12);
        assertEquals(0.0, w.m01(), 1e-12);
    }

    @Test
    void inertiaToWorldSwapsAxesForAQuarterTurn() {
        Matrix3d rod = AngularMath.diagonalInertia(1.0, 2.0, 2.5); // plausivel, assimetrico
        Matrix3d w = AngularMath.inertiaToWorld(rod, new Quaterniond().fromAxisAngleRad(0, 0, 1, PI / 2), new Matrix3d());
        assertEquals(2.0, w.m00(), 1e-12);
        assertEquals(1.0, w.m11(), 1e-12);
        assertEquals(2.5, w.m22(), 1e-12);
    }

    @Test
    void torqueOnASphereGivesTorqueOverInertia() {
        Matrix3d sphere = AngularMath.solidSphereInertia(10.0, 0.5);
        Vector3d alpha = AngularMath.eulerAngularAcceleration(sphere, new Vector3d(3, 4, 5), new Vector3d(0, 0, 2), new Vector3d());
        assertVec(new Vector3d(0, 0, 2.0), alpha, 1e-12); // omega x I omega = 0 para esfera
        assertThrows(IllegalArgumentException.class,
                () -> AngularMath.eulerAngularAcceleration(new Matrix3d().zero(), new Vector3d(), new Vector3d(), new Vector3d()));
    }

    @Test
    void torqueFreeAsymmetricTopConservesAngularMomentumAndEnergy() {
        Matrix3d inertia = AngularMath.diagonalInertia(1.0, 2.0, 2.8);
        double[] w = {0.1, 3.0, 0.2}; // perto do eixo intermediario (instavel)
        Vector3d omega = new Vector3d(w[0], w[1], w[2]);
        double l0 = inertia.transform(omega, new Vector3d()).length();
        double e0 = AngularMath.rotationalKineticEnergy(inertia, omega);
        Integrators.Derivative f = (t, y, dy) -> {
            Vector3d a = AngularMath.eulerAngularAcceleration(inertia, new Vector3d(y[0], y[1], y[2]), new Vector3d(), new Vector3d());
            dy[0] = a.x; dy[1] = a.y; dy[2] = a.z;
        };
        double dt = 0.001;
        for (int i = 0; i < 20000; i++) { // 20 s
            Integrators.rk4(f, i * dt, w, dt);
        }
        Vector3d end = new Vector3d(w[0], w[1], w[2]);
        assertEquals(l0, inertia.transform(end, new Vector3d()).length(), 1e-8 * l0);
        assertEquals(e0, AngularMath.rotationalKineticEnergy(inertia, end), 1e-8 * e0);
    }

    @Test
    void rejectsInvalidInputs() {
        Quaterniond q = new Quaterniond();
        assertThrows(IllegalArgumentException.class, () -> AngularMath.integrateOrientationWorld(q, new Vector3d(Double.NaN, 0, 0), 0.1));
        assertThrows(IllegalArgumentException.class, () -> AngularMath.integrateOrientationWorld(q, new Vector3d(1, 0, 0), -0.1));
        assertThrows(IllegalArgumentException.class, () -> AngularMath.angularVelocityBetween(q, q, 0.0, new Vector3d()));
    }
}
