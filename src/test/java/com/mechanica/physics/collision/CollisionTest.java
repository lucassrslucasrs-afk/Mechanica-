package com.mechanica.physics.collision;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class CollisionTest {
    private static final double DT = 0.05;
    private static final double G = Constants.STANDARD_GRAVITY;

    /** Terreno definido por funcao; chao com topo em y = 0. */
    private static final class Ground implements TerrainView {
        final Map<GridPos, CellShape> extra = new HashMap<>();
        Function<GridPos, CellShape> base = p -> p.y() < 0 ? CellShape.FULL : CellShape.EMPTY;
        int unloadedFromX = Integer.MAX_VALUE;

        @Override
        public boolean isLoaded(GridPos p) {
            return p.x() < unloadedFromX;
        }

        @Override
        public CellShape shape(GridPos p) {
            CellShape e = extra.get(p);
            return e != null ? e : base.apply(p);
        }
    }

    private record Made(RigidBody body, BodyShape shape) {}

    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    /** Bloco macico de sx × sy × sz, com o centro em {@code at}. */
    private static Made block(int sx, int sy, int sz, double density, Surface surface, Vector3d at, Quaterniond q) {
        Map<GridPos, CellShape> cells = new HashMap<>();
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    cells.put(new GridPos(x, y, z), CellShape.solid(surface));
                    m.addBlock(density, x + 0.5, y + 0.5, z + 0.5);
                }
            }
        }
        return new Made(new RigidBody(m.build(), new BodyState(at, q, v(0, 0, 0), v(0, 0, 0))), new BodyShape(cells));
    }

    private static Made block(int sx, int sy, int sz, Vector3d at) {
        return block(sx, sy, sz, 700, Surface.DEFAULT, at, new Quaterniond());
    }

    private static void run(CollisionWorld w, int ticks, RigidBody... bodies) {
        for (int i = 0; i < ticks; i++) {
            for (RigidBody b : bodies) {
                b.applyGravity(1);
            }
            w.step(DT);
        }
    }

    private static double tilt(RigidBody b) {
        return Math.acos(Math.min(1, b.orientation().transform(v(0, 1, 0), new Vector3d()).y));
    }

    // ---------- deteccao ----------

    @Test
    void interiorBlocksAreNotColliders() {
        assertEquals(1, block(1, 1, 1, v(0, 0, 0)).shape.colliderCount());
        assertEquals(26, block(3, 3, 3, v(0, 0, 0)).shape.colliderCount());
        assertEquals(98, block(5, 5, 5, v(0, 0, 0)).shape.colliderCount());
    }

    @Test
    void boxesSeparatedByAnyAxisDoNotTouch() {
        Random r = new Random(29);
        BoxCollision bc = new BoxCollision();
        int touching = 0;
        for (int i = 0; i < 3000; i++) {
            OrientedBox a = random(r);
            OrientedBox b = random(r);
            List<Contact> out = new java.util.ArrayList<>();
            bc.collide(a, b, 0, out);
            boolean inside = sampleOverlap(a, b, r);
            if (inside) {
                assertFalse(out.isEmpty(), "sobrepostas sem contato");
                touching++;
            }
            for (Contact c : out) {
                assertEquals(1, c.normal.length(), 1e-9);
                assertTrue(c.separation <= 1e-9);
                assertTrue(c.normal.dot(v(b.cx - a.cx, b.cy - a.cy, b.cz - a.cz)) > -0.8); // de A para B
            }
            if (!out.isEmpty()) {
                // afastar B pela maior penetracao, na normal, separa as caixas
                double depth = out.stream().mapToDouble(c -> -c.separation).max().orElse(0) + 1e-6;
                b.cx += out.get(0).normal.x * depth;
                b.cy += out.get(0).normal.y * depth;
                b.cz += out.get(0).normal.z * depth;
                assertFalse(sampleOverlap(a, b, r), "ainda sobrepostas");
            }
        }
        assertTrue(touching > 300);
    }

    private static OrientedBox random(Random r) {
        OrientedBox b = new OrientedBox();
        b.cx = 1.6 * r.nextDouble();
        b.cy = 1.6 * r.nextDouble();
        b.cz = 1.6 * r.nextDouble();
        b.setAxes(new Quaterniond().fromAxisAngleRad(r.nextGaussian(), r.nextGaussian(), r.nextGaussian() + 1e-3, 6 * r.nextDouble()), new Vector3d());
        for (int i = 0; i < 3; i++) {
            b.half[i] = 0.2 + 0.5 * r.nextDouble();
        }
        b.faces = OrientedBox.ALL_FACES;
        b.surface = Surface.DEFAULT;
        return b;
    }

    /** Sorteia pontos dentro de A e verifica se algum cai dentro de B. */
    private static boolean sampleOverlap(OrientedBox a, OrientedBox b, Random r) {
        for (int i = 0; i < 300; i++) {
            double[] p = {a.cx - b.cx, a.cy - b.cy, a.cz - b.cz};
            for (int k = 0; k < 3; k++) {
                double s = (2 * r.nextDouble() - 1) * a.half[k];
                for (int c = 0; c < 3; c++) {
                    p[c] += s * a.axes[3 * k + c];
                }
            }
            if (Math.abs(b.dot(0, p[0], p[1], p[2])) < b.half[0] && Math.abs(b.dot(1, p[0], p[1], p[2])) < b.half[1]
                    && Math.abs(b.dot(2, p[0], p[1], p[2])) < b.half[2]) {
                return true;
            }
        }
        return false;
    }

    // ---------- repouso ----------

    @Test
    void aDroppedBlockLandsRestsAndSleeps() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made m = block(3, 2, 4, v(0.3, 5, 0.7));
        int id = w.add(m.body, m.shape);
        run(w, 100, m.body);
        assertEquals(1.0, m.body.position().y(), 0.01); // metade da altura
        assertTrue(tilt(m.body) < 1e-3);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        double y = m.body.position().y();
        run(w, 2000, m.body); // 100 s: nao afunda nem anda
        assertEquals(y, m.body.position().y(), 0);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
    }

    @Test
    void aTiltedBlockSettlesOnAFace() {
        Random r = new Random(1);
        for (int i = 0; i < 20; i++) {
            CollisionWorld w = new CollisionWorld(new Ground());
            Quaterniond q = new Quaterniond().fromAxisAngleRad(r.nextGaussian(), r.nextGaussian(), r.nextGaussian(), 6 * r.nextDouble());
            Made m = block(2, 1, 3, 700, Surface.DEFAULT, v(r.nextDouble(), 4, r.nextDouble()), q);
            int id = w.add(m.body, m.shape);
            run(w, 600, m.body);
            assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id), "caso " + i);
            double y = m.body.position().y();
            assertTrue(Math.abs(y - 0.5) < 0.02 || Math.abs(y - 1) < 0.02 || Math.abs(y - 1.5) < 0.02, "altura " + y);
        }
    }

    @Test
    void stacksStandStill() {
        CollisionWorld w = new CollisionWorld(new Ground());
        RigidBody[] b = new RigidBody[5];
        int last = 0;
        for (int i = 0; i < 5; i++) {
            Made m = block(2, 1, 2, v(0.5, 0.55 + 1.05 * i, 0.5));
            b[i] = m.body;
            last = w.add(m.body, m.shape);
        }
        run(w, 400, b);
        for (int i = 0; i < 5; i++) {
            assertEquals(0.5 + i, b[i].position().y(), 0.05);
            assertEquals(0.5, b[i].position().x(), 0.02);
        }
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(last));
        // retirar a base derruba a pilha
        w.remove(1);
        run(w, 200, b[1], b[2], b[3], b[4]);
        assertEquals(3.5, b[4].position().y(), 0.06);
    }

    @Test
    void overhangTipsOnlyPastTheBalancePoint() {
        // plataforma com borda em x = 0; viga de 6 blocos
        for (double center : new double[] {-0.5, 0.5}) {
            Ground g = new Ground();
            g.base = p -> p.y() < 0 && p.x() < 0 ? CellShape.FULL : CellShape.EMPTY;
            CollisionWorld w = new CollisionWorld(g);
            Made m = block(6, 1, 1, v(center, 0.5, 0.5));
            w.add(m.body, m.shape);
            run(w, 100, m.body);
            if (center < 0) {
                assertEquals(0.5, m.body.position().y(), 0.01);
            } else {
                assertTrue(m.body.position().y() < -5, "deveria ter caido");
            }
        }
    }

    @Test
    void slabsAndStepsUseTheirRealHeight() {
        Ground g = new Ground();
        CellShape slab = CellShape.partial(List.of(new CellBox(0, 0, 0, 1, 0.5, 1)), Surface.DEFAULT);
        g.base = p -> p.y() < 0 ? CellShape.FULL : p.y() == 0 ? slab : CellShape.EMPTY;
        CollisionWorld w = new CollisionWorld(g);
        Made m = block(2, 1, 2, v(0, 3, 0));
        w.add(m.body, m.shape);
        run(w, 100, m.body);
        assertEquals(1.0, m.body.position().y(), 0.01);
    }

    // ---------- atrito e impacto ----------

    @Test
    void slidingStopsAtTheFrictionDistanceWithoutTrippingOnSeams() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made m = block(3, 1, 3, v(0, 0.5, 0));
        w.add(m.body, m.shape);
        run(w, 5, m.body);
        m.body.setVelocity(v(10, 0, 0.7));
        double x0 = m.body.position().x();
        double highest = 0;
        for (int i = 0; i < 100; i++) {
            run(w, 1, m.body);
            highest = Math.max(highest, m.body.position().y());
            assertTrue(tilt(m.body) < 0.02);
        }
        double expected = 100.0 / (2 * 0.6 * G); // v² / (2 mu g)
        assertEquals(expected, m.body.position().x() - x0, 0.06 * expected);
        assertTrue(highest < 0.51, "saltou para " + highest);
    }

    @Test
    void staticFrictionHoldsAndIceDoesNot() {
        for (Surface s : List.of(Surface.DEFAULT, Surface.ICE)) {
            Ground g = new Ground();
            g.base = p -> p.y() < 0 ? CellShape.solid(s) : CellShape.EMPTY;
            CollisionWorld w = new CollisionWorld(g);
            Made m = block(2, 1, 2, 700, s, v(0, 0.5, 0), new Quaterniond());
            w.add(m.body, m.shape);
            run(w, 10, m.body);
            double x = m.body.position().x();
            double push = 0.4 * m.body.massKg() * G; // entre o atrito do gelo e o normal
            for (int i = 0; i < 40; i++) {
                m.body.applyCentralForce(v(push, 0, 0));
                run(w, 1, m.body);
            }
            double moved = m.body.position().x() - x;
            if (s == Surface.DEFAULT) {
                assertEquals(0, moved, 0.01);
            } else {
                assertEquals(0.5 * (0.4 - 0.05) * G * 4, moved, 0.7); // a = (F/m - mu g)
            }
        }
    }

    @Test
    void nothingTunnelsThroughAThinWallEvenAtMaximumSpeed() {
        for (double speed : new double[] {20, 80, RigidBody.MAX_SPEED}) {
            Ground g = new Ground();
            g.base = p -> p.x() == 30 ? CellShape.FULL : CellShape.EMPTY;
            CollisionWorld w = new CollisionWorld(g);
            Made m = block(1, 1, 1, 700, Surface.DEFAULT, v(0.5, 0.5, 0.5), new Quaterniond().fromAxisAngleRad(1, 1, 0, 0.5));
            w.add(m.body, m.shape);
            m.body.setVelocity(v(speed, 0, 0));
            double max = 0;
            for (int i = 0; i < 60; i++) {
                w.step(DT);
                max = Math.max(max, m.body.position().x());
            }
            assertTrue(max > 28 && max < 30, speed + " m/s chegou a " + max);
        }
    }

    @Test
    void bouncySurfaceReturnsTheExpectedHeight() {
        Ground g = new Ground();
        CollisionWorld w = new CollisionWorld(g);
        Made m = block(1, 1, 1, 700, new Surface(0.5, 0.5), v(0.5, 5.5, 0.5), new Quaterniond());
        w.add(m.body, m.shape);
        double top = 0;
        boolean hit = false;
        for (int i = 0; i < 40; i++) {
            run(w, 1, m.body);
            hit |= m.body.velocity().y() > 0;
            top = hit ? Math.max(top, m.body.position().y() - 0.5) : 0;
        }
        assertEquals(5 * 0.25, top, 0.35); // e² h
        // sem elasticidade nao quica
        Made dead = block(1, 1, 1, v(5.5, 5.5, 0.5));
        w.add(dead.body, dead.shape);
        for (int i = 0; i < 40; i++) {
            run(w, 1, dead.body);
            assertTrue(dead.body.velocity().y() < 0.05);
        }
    }

    // ---------- entre estruturas ----------

    @Test
    void collisionBetweenBodiesConservesMomentum() {
        Ground g = new Ground();
        g.base = p -> CellShape.EMPTY;
        Random r = new Random(5);
        for (int trial = 0; trial < 20; trial++) {
            CollisionWorld w = new CollisionWorld(g);
            Made a = block(2, 2, 2, 700, Surface.DEFAULT, v(0, 0, 0), new Quaterniond().fromAxisAngleRad(1, r.nextDouble(), 0, r.nextDouble()));
            Made b = block(1, 3, 1, 2000, Surface.DEFAULT, v(6, r.nextDouble(), r.nextDouble()), new Quaterniond().fromAxisAngleRad(0, 1, 1, r.nextDouble()));
            w.add(a.body, a.shape);
            w.add(b.body, b.shape);
            a.body.setVelocity(v(8, 0, 0));
            b.body.setVelocity(v(-4, 0, 0));
            Vector3d p = momentum(a.body, b.body);
            Vector3d l = angular(a.body, b.body);
            double e = a.body.kineticEnergy() + b.body.kineticEnergy();
            for (int i = 0; i < 60; i++) {
                w.step(DT);
                double now = a.body.kineticEnergy() + b.body.kineticEnergy();
                assertTrue(now <= e * 1.001, "energia criada: " + now + " > " + e);
                e = now;
            }
            assertTrue(momentum(a.body, b.body).distance(p) < 1e-6 * 50_000);
            assertTrue(angular(a.body, b.body).distance(l) < 0.02 * 50_000, "" + angular(a.body, b.body).distance(l));
            assertTrue(a.body.velocity().x() < 7.9); // bateram
        }
    }

    private static Vector3d momentum(RigidBody... bodies) {
        Vector3d p = new Vector3d();
        for (RigidBody b : bodies) {
            p.fma(b.massKg(), b.velocity());
        }
        return p;
    }

    private static Vector3d angular(RigidBody... bodies) {
        Vector3d l = new Vector3d();
        for (RigidBody b : bodies) {
            l.add(b.angularMomentum()).add(new Vector3d(b.position()).cross(new Vector3d(b.velocity()).mul(b.massKg())));
        }
        return l;
    }

    @Test
    void aHeavyBodyWakesAndPushesASleepingOne() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made still = block(1, 1, 1, 200, Surface.DEFAULT, v(10.5, 0.5, 0.5), new Quaterniond());
        int id = w.add(still.body, still.shape);
        run(w, 40, still.body);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        Made ram = block(3, 2, 3, 3000, Surface.ICE, v(0, 1, 0.5), new Quaterniond());
        w.add(ram.body, ram.shape);
        ram.body.setVelocity(v(10, 0, 0));
        run(w, 40, still.body, ram.body);
        assertTrue(still.body.position().x() > 12);
        assertTrue(ram.body.velocity().x() > 4); // 54 t contra 200 kg: quase nao perde velocidade
        assertTrue(still.body.position().x() - ram.body.position().x() > 1.95); // nao se atravessam
    }

    // ---------- mundo ----------

    @Test
    void sleepersWakeWhenTheGroundOrTheForcesChange() {
        Ground g = new Ground();
        CollisionWorld w = new CollisionWorld(g);
        Made m = block(1, 1, 1, v(0.5, 0.5, 0.5));
        int id = w.add(m.body, m.shape);
        run(w, 40, m.body);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                g.extra.put(new GridPos(x, -1, z), CellShape.EMPTY);
            }
        }
        w.onTerrainChanged(new GridPos(50, 0, 0)); // longe: nao acorda
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        w.onTerrainChanged(new GridPos(0, -1, 0));
        run(w, 40, m.body);
        assertEquals(-0.5, m.body.position().y(), 0.02); // caiu no buraco
        run(w, 40, m.body);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        m.body.applyCentralForce(v(0, 5 * m.body.massKg() * G, 0));
        run(w, 1, m.body);
        assertEquals(CollisionWorld.Activity.ACTIVE, w.activity(id));
        assertTrue(m.body.velocity().y() > 1);
    }

    @Test
    void bodiesFreezeAtTheEdgeOfLoadedChunks() {
        Ground g = new Ground();
        g.unloadedFromX = 16;
        CollisionWorld w = new CollisionWorld(g);
        Made m = block(2, 1, 2, 700, Surface.ICE, v(5, 0.5, 5), new Quaterniond());
        int id = w.add(m.body, m.shape);
        m.body.setVelocity(v(10, 0, 0));
        run(w, 60, m.body);
        assertEquals(CollisionWorld.Activity.FROZEN, w.activity(id));
        assertTrue(m.body.position().x() < 15.1);
        assertEquals(0, m.body.velocity().length(), 0);
        g.unloadedFromX = Integer.MAX_VALUE;
        m.body.setVelocity(v(1, 0, 0));
        run(w, 5, m.body);
        assertEquals(CollisionWorld.Activity.ACTIVE, w.activity(id));
    }

    // ---------- entidades ----------

    @Test
    void entitiesStandOnAndAreStoppedByStructures() {
        Made m = block(5, 1, 5, v(0, 10.5, 0)); // conves com topo em y = 11
        EntityCollision ec = new EntityCollision();
        Vector3d player = v(0.2, 12.4, 0.3);
        EntityCollision.Result r = ec.move(m.body, m.shape, player, 0.6, 1.8, v(0.1, -1, 0));
        assertTrue(r.onGround());
        assertEquals(11.9, player.y + r.motion().y, 1e-3);
        assertEquals(0.1, r.motion().x, 1e-6); // continua andando
        assertEquals(11, r.support().y, 0.01);
        // parede: bate de lado, desliza
        Vector3d beside = v(-3.5, 10.5, 0);
        EntityCollision.Result wall = ec.move(m.body, m.shape, beside, 0.6, 1.8, v(2, 0, 0.5));
        assertFalse(wall.onGround());
        assertEquals(-2.5 - 0.3, beside.x + wall.motion().x, 1e-3);
        assertEquals(0.5, wall.motion().z, 1e-6);
        // longe: nada muda
        assertTrue(ec.move(m.body, m.shape, v(50, 50, 50), 0.6, 1.8, v(1, 2, 3)).motion().distance(v(1, 2, 3)) < 1e-9);
    }

    @Test
    void entitiesStandOnGentleSlopesAndSlideOffSteepOnes() {
        EntityCollision ec = new EntityCollision();
        for (double angle : new double[] {0.35, 1.1}) {
            Made m = block(9, 1, 9, 700, Surface.DEFAULT, v(0, 0, 0), new Quaterniond().fromAxisAngleRad(0, 0, 1, angle));
            Vector3d p = v(0, 3, 0);
            EntityCollision.Result r = null;
            for (int i = 0; i < 20; i++) {
                r = ec.move(m.body, m.shape, p, 0.6, 1.8, v(0, -0.3, 0));
                p.add(r.motion());
            }
            assertEquals(angle < 0.7, r.onGround());
            if (angle < 0.7) {
                assertEquals(0, p.x, 1e-6);
            } else {
                assertTrue(Math.abs(p.x) > 0.5); // escorregou
            }
        }
    }

    @Test
    void largeStructureStaysWithinBudgetWithFewContacts() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made m = block(24, 4, 20, v(0, 2.5, 0)); // 1920 blocos
        w.add(m.body, m.shape);
        run(w, 15, m.body);
        assertTrue(w.contactCount() > 3 && w.contactCount() <= 20, "" + w.contactCount());
        assertEquals(2, m.body.position().y(), 0.02);
        assertTrue(tilt(m.body) < 0.002);
    }

    @Test
    void rejectsInvalidInputs() {
        CollisionWorld w = new CollisionWorld(new Ground());
        assertThrows(IllegalArgumentException.class, () -> w.step(0));
        assertThrows(IllegalArgumentException.class, () -> w.body(9));
        assertThrows(IllegalArgumentException.class, () -> w.add(null, null));
        assertThrows(IllegalArgumentException.class, () -> new BodyShape(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new CellBox(0, 0, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Surface(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Surface(1, 1.5));
    }

    // ---------- corpos presos ----------

    /** Vareta de 5 blocos deitada em y = 1, girando em torno do centro dela. */
    private static Made held(double omega) {
        Made m = block(5, 1, 1, v(0, 1.5, 0));
        m.body.setDriven(true);
        m.body.setAngularVelocity(v(0, omega, 0));
        return m;
    }

    @Test
    void drivenBodyIgnoresForcesAndPushesOthers() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made arm = held(1.0);
        Made crate = block(1, 1, 1, 7000, Surface.DEFAULT, v(1.5, 0.5, -1.5), new Quaterniond());
        w.add(arm.body, arm.shape);
        w.add(crate.body, crate.shape);
        run(w, 20, crate.body); // a caixa assenta por baixo da vareta, que passa por cima
        assertEquals(1.5, crate.body.position().x(), 0.01);
        Made tall = block(1, 2, 1, 7000, Surface.DEFAULT, v(-1.5, 1.0, 1.5), new Quaterniond());
        w.add(tall.body, tall.shape);
        run(w, 60, crate.body, tall.body);
        assertTrue(tall.body.position().distance(v(-1.5, 1.0, 1.5)) > 0.5, "nao foi empurrada: " + tall.body.position());
        assertEquals(0.0, arm.body.position().distance(v(0, 1.5, 0)), 1e-12); // pesada como for, a caixa nao a tira do lugar
        assertEquals(1.0, arm.body.angularVelocity().y(), 1e-12);
    }

    @Test
    void turningBodyWakesWhatRestsOnIt() {
        CollisionWorld w = new CollisionWorld(new Ground());
        Made arm = held(0.0);
        Made crate = block(1, 1, 1, v(2, 2.5, 0));
        w.add(arm.body, arm.shape);
        int id = w.add(crate.body, crate.shape);
        run(w, 100, crate.body);
        assertEquals(CollisionWorld.Activity.SLEEPING, w.activity(id));
        assertEquals(2.5, crate.body.position().y(), 0.02);
        arm.body.setAngularVelocity(v(0, 0.5, 0));
        run(w, 20, crate.body);
        assertTrue(Math.abs(crate.body.position().z()) > 0.5, "ficou para tras: " + crate.body.position()); // vai de carona
        assertEquals(2.5, crate.body.position().y(), 0.05);
    }

    @Test
    void terrainDepthSeesOnlyWhatIsInside() {
        Ground g = new Ground();
        CollisionWorld w = new CollisionWorld(g);
        Made arm = held(0.0);
        int id = w.add(arm.body, arm.shape);
        assertEquals(0.0, w.terrainDepth(id), 1e-9);
        g.extra.put(new GridPos(-1, 1, 2), CellShape.FULL); // no caminho da ponta
        assertEquals(0.0, w.terrainDepth(id), 1e-9);
        arm.body.moveTo(new BodyState(v(0, 1.5, 0), new Quaterniond().fromAxisAngleRad(0, 1, 0, -Math.PI / 2), v(0, 0, 0), v(0, 0, 0)));
        assertTrue(w.terrainDepth(id) > 0.3, "" + w.terrainDepth(id));
        assertFalse(w.unloaded(id));
        g.unloadedFromX = 0;
        assertTrue(w.unloaded(id));
    }
}
