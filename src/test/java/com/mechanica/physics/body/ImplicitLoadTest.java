package com.mechanica.physics.body;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class ImplicitLoadTest {
    private static final double DT = 0.05;

    private static RigidBody body(Vector3d v, Vector3d w) {
        return new RigidBody(MassProperties.box(100, new Vector3d(), 1, 2, 3),
                new BodyState(new Vector3d(), new Quaterniond().fromAxisAngleRad(0, 0.6, 0.8, 1), v, w));
    }

    private static void damp(RigidBody b, double linear, double angular) {
        b.applyCentralForce(new Vector3d(b.velocity()).mul(-linear));
        b.applyTorque(new Vector3d(b.angularVelocity()).mul(-angular));
    }

    @Test
    void strongDampingNeverReversesTheMotion() {
        RigidBody direct = body(new Vector3d(10, 0, 0), new Vector3d(0, 3, 0));
        RigidBody implicit = body(new Vector3d(10, 0, 0), new Vector3d(0, 3, 0));
        for (int i = 0; i < 10; i++) {
            damp(direct, 10_000, 20_000);
            direct.step(DT);
            double before = implicit.velocity().x();
            ImplicitLoad.apply(implicit, b -> damp(b, 10_000, 20_000), DT);
            implicit.step(DT);
            assertTrue(implicit.velocity().x() >= 0 && implicit.velocity().x() < before);
        }
        assertTrue(direct.limited() || direct.velocity().length() > 100); // passo direto explode
        assertTrue(implicit.velocity().length() < 1e-3 && implicit.angularVelocity().length() < 1e-3);
    }

    @Test
    void weakForcesAreUnchanged() {
        RigidBody a = body(new Vector3d(10, 0, 0), new Vector3d(0, 1, 0));
        RigidBody b = body(new Vector3d(10, 0, 0), new Vector3d(0, 1, 0));
        damp(a, 1, 1);
        ImplicitLoad.apply(b, x -> damp(x, 1, 1), DT);
        assertEquals(a.force().x(), b.force().x(), 0.01);
        assertEquals(a.torque().y(), b.torque().y(), 0.01);
    }

    @Test
    void terminalVelocityAndRestAreExact() {
        // peso equilibrado pela forca: nada pode mudar
        RigidBody b = body(new Vector3d(0, -9.80665, 0), new Vector3d());
        for (int i = 0; i < 100; i++) {
            b.applyGravity(1);
            ImplicitLoad.apply(b, x -> damp(x, 100, 0), DT);
            b.step(DT);
        }
        assertEquals(-9.80665, b.velocity().y(), 1e-6);
    }
}
