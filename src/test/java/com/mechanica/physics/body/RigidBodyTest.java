package com.mechanica.physics.body;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.Constants;
import java.util.Random;
import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;

class RigidBodyTest {
    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    private static void assertVec(Vector3dc e, Vector3dc a, double tol) {
        assertEquals(e.x(), a.x(), tol);
        assertEquals(e.y(), a.y(), tol);
        assertEquals(e.z(), a.z(), tol);
    }

    private static void assertMatrix(Matrix3dc e, Matrix3dc a, double tol) {
        assertVec(v(e.m00(), e.m01(), e.m02()), v(a.m00(), a.m01(), a.m02()), tol);
        assertVec(v(e.m10(), e.m11(), e.m12()), v(a.m10(), a.m11(), a.m12()), tol);
        assertVec(v(e.m20(), e.m21(), e.m22()), v(a.m20(), a.m21(), a.m22()), tol);
    }

    private static MassProperties blocks(int sx, int sy, int sz, double mass, int ox, int oy, int oz) {
        MassProperties.Accumulator a = new MassProperties.Accumulator();
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    a.addBlock(mass, ox + x + 0.5, oy + y + 0.5, oz + z + 0.5);
                }
            }
        }
        return a.build();
    }

    // ---------- massa e inercia ----------

    @Test
    void blocksAddUpToTheAnalyticBox() {
        MassProperties m = blocks(4, 2, 3, 100, 0, 0, 0);
        MassProperties box = MassProperties.box(2400, v(2, 1, 1.5), 4, 2, 3);
        assertEquals(2400, m.massKg(), 1e-9);
        assertVec(box.center(), m.center(), 1e-12);
        assertMatrix(box.inertia(), m.inertia(), 1e-9);
        // longe da origem da o mesmo tensor
        assertMatrix(box.inertia(), blocks(4, 2, 3, 100, 1_000_000, 60, -2_000_000).inertia(), 1e-3);
    }

    @Test
    void asymmetricShapesHaveProductsOfInertia() {
        // dois blocos na diagonal em XY: Ixy = -soma m x y (relativo ao centro)
        MassProperties m = new MassProperties.Accumulator().addBlock(10, 0, 0, 0).addBlock(10, 2, 2, 0).build();
        assertVec(v(1, 1, 0), m.center(), 1e-12);
        assertEquals(-20, m.inertia().m01(), 1e-12);
        assertEquals(20 + 20.0 / 6, m.inertia().m00(), 1e-12);
        assertEquals(40 + 20.0 / 6, m.inertia().m22(), 1e-12);
        assertMatrix(new Matrix3d(), new Matrix3d(m.inertia()).mul(m.inverseInertia()), 1e-12);
    }

    @Test
    void addingAndRemovingPartsIsConsistent() {
        MassProperties body = blocks(5, 1, 3, 700, 0, 0, 0);
        MassProperties cargo = MassProperties.box(5000, v(1, 1.5, 0.5), 1, 1, 1);
        MassProperties loaded = body.plus(cargo);
        assertEquals(15 * 700 + 5000, loaded.massKg(), 1e-9);
        MassProperties back = loaded.minus(cargo);
        assertVec(body.center(), back.center(), 1e-9);
        assertMatrix(body.inertia(), back.inertia(), 1e-6);
        assertThrows(IllegalArgumentException.class, () -> cargo.minus(cargo));
        assertThrows(IllegalArgumentException.class, () -> MassProperties.box(0, v(0, 0, 0), 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new MassProperties.Accumulator().addBlock(-1, 0, 0, 0));
        assertThrows(IllegalStateException.class, () -> new MassProperties.Accumulator().build());
    }

    // ---------- translacao ----------

    @Test
    void projectileFollowsTheParabolaExactly() {
        RigidBody b = new RigidBody(blocks(2, 2, 2, 100, 0, 0, 0), new BodyState(v(0, 100, 0), new Quaterniond(), v(10, 5, 0), v(0, 0, 0)));
        for (int i = 0; i < 60; i++) {
            b.applyGravity(1);
            b.step(0.05);
        }
        double g = Constants.STANDARD_GRAVITY;
        assertVec(v(30, 100 + 15 - 0.5 * g * 9, 0), b.position(), 1e-9);
        assertVec(v(10, 5 - 3 * g, 0), b.velocity(), 1e-9);
        assertFalse(b.limited());
    }

    @Test
    void centralForceDoesNotRotateAndOffCenterDoes() {
        RigidBody b = new RigidBody(MassProperties.box(600, v(0, 0, 0), 1, 1, 1), BodyState.atRest(v(5, 5, 5)));
        b.applyForce(v(0, 0, 60), v(5, 5, -3)); // linha de acao pelo centro
        b.step(1);
        assertEquals(0, b.angularVelocity().length(), 1e-15);
        assertVec(v(0, 0, 0.1), b.velocity(), 1e-12);
        b.applyForce(v(0, 0, 10), v(6, 5, 5)); // braco +X, forca +Z: torque -Y
        b.step(0.1);
        assertVec(v(0, -10 * 0.1 / 100, 0), b.angularVelocity(), 1e-9); // I = 600/6 = 100
        b.step(0.1); // forcas foram zeradas
        assertVec(v(0, -0.01, 0), b.angularVelocity(), 1e-9);
    }

    @Test
    void impulseConservesMomentum() {
        RigidBody b = new RigidBody(blocks(4, 2, 3, 100, 0, 0, 0), new BodyState(v(1, 2, 3),
                new Quaterniond().fromAxisAngleRad(1, 2, 3, 0.7), v(1, 0, 0), v(0.1, 0.2, 0.3)));
        Vector3d l = new Vector3d(b.angularMomentum());
        Vector3d j = v(50, -20, 70);
        Vector3d at = v(2, 3, 1);
        b.applyImpulse(j, at);
        assertVec(v(1 + 50 / 2400.0, -20 / 2400.0, 70 / 2400.0), b.velocity(), 1e-12);
        assertVec(l.add(new Vector3d(at).sub(v(1, 2, 3)).cross(j)), b.angularMomentum(), 1e-9);
    }

    // ---------- rotacao ----------

    @Test
    void steadySpinReturnsAfterAFullTurn() {
        RigidBody b = new RigidBody(MassProperties.box(100, v(0, 0, 0), 2, 1, 3), new BodyState(v(0, 0, 0), new Quaterniond(),
                v(0, 0, 0), v(0, Math.PI, 0)));
        for (int i = 0; i < 40; i++) {
            b.step(0.05); // 2 s a meia volta por segundo
        }
        assertVec(v(1, 0, 0), b.toWorld(v(1, 0, 0), new Vector3d()), 1e-9);
        assertVec(v(0, Math.PI, 0), b.angularVelocity(), 1e-9);
    }

    @Test
    void torqueFreeTumblingConservesMomentumAndEnergy() {
        // em torno do eixo intermediario, instavel: o corpo capota sozinho (efeito Dzhanibekov)
        MassProperties m = MassProperties.box(1000, v(0, 0, 0), 1, 4, 2); // Iy < Iz < Ix... intermediario = Z
        RigidBody b = new RigidBody(m, new BodyState(v(0, 0, 0), new Quaterniond(), v(0, 0, 0), v(0.01, 0.01, 3)));
        Vector3d l = new Vector3d(b.angularMomentum());
        double e = b.kineticEnergy();
        boolean flipped = false;
        for (int i = 0; i < 1200; i++) { // 60 s
            b.step(0.05);
            flipped |= b.orientation().transform(v(0, 0, 1), new Vector3d()).z < -0.9;
            assertEquals(e, b.kineticEnergy(), 2e-3 * e);
        }
        assertVec(l, b.angularMomentum(), 1e-9 * l.length());
        assertTrue(flipped);
        assertEquals(1.0, new Quaterniond(b.orientation()).dot(b.orientation()), 1e-12);
    }

    @Test
    void rotationConvergesWithSecondOrder() {
        // erro contra um passo muito fino cai ~4x quando dt cai pela metade
        double[] error = new double[2];
        Quaterniond reference = tumble(1.0 / 8192);
        for (int k = 0; k < 2; k++) {
            error[k] = 1 - Math.abs(tumble(k == 0 ? 1.0 / 64 : 1.0 / 128).dot(reference));
        }
        double order = Math.log(Math.sqrt(error[0] / error[1])) / Math.log(2);
        assertEquals(2.0, order, 0.2);
    }

    private static Quaterniond tumble(double dt) {
        RigidBody b = new RigidBody(MassProperties.box(1000, v(0, 0, 0), 1, 4, 2), new BodyState(v(0, 0, 0), new Quaterniond(),
                v(0, 0, 0), v(0.5, 0.8, 1.0)));
        for (int i = 0; i < Math.round(4 / dt); i++) {
            b.applyTorque(v(100, -50, 30));
            b.step(dt);
        }
        return new Quaterniond(b.orientation());
    }

    // ---------- referenciais e massa variavel ----------

    @Test
    void localAndWorldPointsAreInverse() {
        RigidBody b = new RigidBody(blocks(4, 2, 3, 100, 0, 0, 0), new BodyState(v(100, 70, -30),
                new Quaterniond().fromAxisAngleRad(1, 1, 0, 1.2), v(1, 2, 3), v(0.3, -0.2, 0.5)));
        Vector3d p = v(3.2, 0.1, -1);
        assertVec(p, b.toLocal(b.toWorld(p, new Vector3d()), new Vector3d()), 1e-12);
        assertVec(b.position(), b.toWorld(b.mass().center(), new Vector3d()), 1e-12);
        // velocidade do ponto = derivada numerica da posicao dele
        Vector3d w0 = b.toWorld(p, new Vector3d());
        Vector3d vel = b.velocityAt(w0, new Vector3d());
        b.step(1e-6);
        assertVec(vel, b.toWorld(p, new Vector3d()).sub(w0).mul(1e6), 1e-4);
    }

    @Test
    void changingMassMovesNoBlock() {
        MassProperties body = blocks(5, 1, 3, 700, 0, 0, 0);
        RigidBody b = new RigidBody(body, new BodyState(v(10, 64, 10), new Quaterniond().fromAxisAngleRad(0, 1, 0, 0.6), v(3, 0, 1), v(0, 0.5, 0.1)));
        Vector3d local = v(4.5, 0.5, 2.5);
        Vector3d where = b.toWorld(local, new Vector3d());
        Vector3d speed = b.velocityAt(where, new Vector3d());
        b.setMass(body.plus(MassProperties.box(20_000, v(0.5, 1.5, 0.5), 1, 1, 1)));
        assertVec(where, b.toWorld(local, new Vector3d()), 1e-9);
        assertVec(speed, b.velocityAt(where, new Vector3d()), 1e-9);
        assertVec(v(0, 0.5, 0.1), b.angularVelocity(), 1e-12);
        b.setMass(body); // descarregar devolve o movimento original
        assertVec(v(10, 64, 10), b.position(), 1e-9);
        assertVec(v(3, 0, 1), b.velocity(), 1e-9);
    }

    // ---------- seguranca ----------

    @Test
    void safetyLimitsAreAppliedAndReported() {
        RigidBody b = new RigidBody(MassProperties.box(1, v(0, 0, 0), 1, 1, 1), BodyState.atRest(v(0, 0, 0)));
        b.applyCentralForce(v(1e9, 0, 0));
        b.applyTorque(v(0, 1e9, 0));
        b.step(0.05);
        assertTrue(b.limited());
        assertEquals(RigidBody.MAX_SPEED, b.velocity().length(), 1e-9);
        assertTrue(b.angularVelocity().length() <= RigidBody.MAX_ANGULAR_SPEED + 1e-9);
        b.step(0.05);
        assertFalse(b.limited());
    }

    @Test
    void stateSurvivesSavingAndRejectsCorruption() throws Exception {
        Random r = new Random(28);
        for (int i = 0; i < 50; i++) {
            BodyState s = new BodyState(v(r.nextGaussian() * 1e4, 64, r.nextGaussian()),
                    new Quaterniond().fromAxisAngleRad(r.nextDouble(), 1, r.nextDouble(), r.nextDouble()), v(1, 2, 3), v(0.1, 0.2, 0.3));
            RigidBody a = new RigidBody(blocks(2, 1, 3, 50, 0, 0, 0), s);
            RigidBody b = new RigidBody(a.mass(), BodyState.fromStored(a.state().toArray()));
            assertVec(a.position(), b.position(), 0);
            assertVec(a.angularMomentum(), b.angularMomentum(), 1e-9);
        }
        double[] ok = BodyState.atRest(v(1, 2, 3)).toArray();
        assertThrows(DataCorruptionException.class, () -> BodyState.fromStored(new double[3]));
        for (int i = 0; i < ok.length; i++) {
            double[] bad = ok.clone();
            bad[i] = Double.NaN;
            assertThrows(DataCorruptionException.class, () -> BodyState.fromStored(bad));
        }
        double[] far = ok.clone();
        far[0] = 1e12;
        assertThrows(DataCorruptionException.class, () -> BodyState.fromStored(far));
        double[] notUnit = ok.clone();
        notUnit[6] = 0;
        assertThrows(DataCorruptionException.class, () -> BodyState.fromStored(notUnit));
    }

    @Test
    void rejectsInvalidInputs() {
        RigidBody b = new RigidBody(MassProperties.box(1, v(0, 0, 0), 1, 1, 1), BodyState.atRest(v(0, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> b.step(0));
        assertThrows(IllegalArgumentException.class, () -> b.applyForce(v(Double.NaN, 0, 0), v(0, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> b.applyCentralForce(v(0, Double.POSITIVE_INFINITY, 0)));
        assertThrows(IllegalArgumentException.class, () -> b.setMass(null));
        b.step(1);
        assertVec(v(0, 0, 0), b.position(), 0); // entradas recusadas nao deixaram residuo
    }
}
