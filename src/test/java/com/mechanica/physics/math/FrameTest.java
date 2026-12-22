package com.mechanica.physics.math;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class FrameTest {
    private static void assertVec(Vector3d expected, Vector3d actual, double tol) {
        assertEquals(expected.x, actual.x, tol);
        assertEquals(expected.y, actual.y, tol);
        assertEquals(expected.z, actual.z, tol);
    }

    @Test
    void quarterTurnAboutYMapsZToX() {
        Frame f = new Frame(new Vector3d(1, 2, 3), new Quaterniond().fromAxisAngleRad(0, 1, 0, Math.PI / 2));
        assertVec(new Vector3d(2, 2, 3), f.toParent(new Vector3d(0, 0, 1), new Vector3d()), 1e-12);
        assertVec(new Vector3d(1, 0, 0), f.directionToParent(new Vector3d(0, 0, 1), new Vector3d()), 1e-12);
    }

    @Test
    void toLocalInvertsToParent() {
        Frame f = new Frame(new Vector3d(5, -2, 7), new Quaterniond().fromAxisAngleRad(1, 2, 3, 1.1).normalize());
        Vector3d p = new Vector3d(0.3, -4.0, 9.0);
        Vector3d back = f.toLocal(f.toParent(p, new Vector3d()), new Vector3d());
        assertVec(p, back, 1e-12);
    }

    @Test
    void inverseAndCompose() {
        Frame a = new Frame(new Vector3d(1, 2, 3), new Quaterniond().fromAxisAngleRad(0, 1, 0, 0.5));
        Frame b = new Frame(new Vector3d(-1, 0.5, 2), new Quaterniond().fromAxisAngleRad(1, 0, 0, -0.9));
        Vector3d p = new Vector3d(0.7, 0.1, -2.0);
        // (a o b)(p) == a(b(p))
        Vector3d direct = a.toParent(b.toParent(p, new Vector3d()), new Vector3d());
        assertVec(direct, a.compose(b).toParent(p, new Vector3d()), 1e-12);
        // a o a^-1 e identidade
        Frame id = a.compose(a.inverse());
        assertVec(p, id.toParent(p, new Vector3d()), 1e-12);
        assertVec(p, Frame.identity().toParent(p, new Vector3d()), 1e-15);
    }

    @Test
    void frameIsImmutableCopyAndNormalizes() {
        Vector3d pos = new Vector3d(1, 1, 1);
        Quaterniond q = new Quaterniond(0, 0, 2, 0); // nao unitario
        Frame f = new Frame(pos, q);
        pos.set(9, 9, 9);
        assertEquals(1.0, f.position().x(), 0.0);
        Quaterniond o = new Quaterniond(f.orientation());
        assertEquals(1.0, Math.sqrt(o.x * o.x + o.y * o.y + o.z * o.z + o.w * o.w), 1e-15);
        assertThrows(IllegalArgumentException.class, () -> new Frame(new Vector3d(Double.NaN, 0, 0), new Quaterniond()));
        assertThrows(IllegalArgumentException.class, () -> new Frame(pos, new Quaterniond(Double.NaN, 0, 0, 1)));
    }
}
