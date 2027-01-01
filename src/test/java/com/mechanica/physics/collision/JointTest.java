package com.mechanica.physics.collision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridPos;
import java.util.Map;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Cabo, mola e engate contra a fisica de livro: pendulo, queda ate esticar, oscilador, reboque e cabo arrebentando. */
class JointTest {
    private static final double DT = 0.05;
    private static final double G = Constants.STANDARD_GRAVITY;
    private static final Vector3d CENTER = new Vector3d(0.5, 0.5, 0.5);

    /** Ceu aberto: nada para bater. */
    private static final TerrainView SKY = new TerrainView() {
        @Override
        public boolean isLoaded(GridPos p) {
            return true;
        }

        @Override
        public CellShape shape(GridPos p) {
            return CellShape.EMPTY;
        }
    };

    /** Um bloco de 700 kg com o centro em {@code c}. */
    private static RigidBody block(Vector3d c) {
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        m.addBlock(700, 0.5, 0.5, 0.5);
        return new RigidBody(m.build(), new BodyState(new Vector3d(c), new Quaterniond(), new Vector3d(), new Vector3d()));
    }

    private static BodyShape cube() {
        return new BodyShape(Map.of(new GridPos(0, 0, 0), CellShape.solid(Surface.DEFAULT)));
    }

    private static Vector3d center(RigidBody b) {
        return b.toWorld(CENTER, new Vector3d());
    }

    @Test
    void ropePendulumSwingsWithTheBookPeriod() {
        CollisionWorld w = new CollisionWorld(SKY);
        double length = 4.0;
        double angle = Math.toRadians(15);
        Vector3d top = new Vector3d(0, 20, 0);
        RigidBody bob = block(new Vector3d(0, 20, 0));
        int id = w.add(bob, cube());
        Vector3d start = new Vector3d(length * Math.sin(angle), 20 - length * Math.cos(angle), 0);
        Vector3d offset = bob.toWorld(CENTER, new Vector3d()).sub(bob.position());
        bob.moveTo(new BodyState(new Vector3d(start).sub(offset), new Quaterniond(), new Vector3d(), new Vector3d()));
        w.addJoint(Joint.rope(0, top, id, CENTER, length, 0.0));
        double lastX = center(bob).x;
        double firstCross = -1;
        double period = -1;
        int crossings = 0;
        double maxStretch = 0;
        for (int i = 0; i < 400; i++) {
            bob.applyGravity(1);
            w.step(DT);
            Vector3d c = center(bob);
            maxStretch = Math.max(maxStretch, c.distance(top) - length);
            if (lastX > 0 && c.x <= 0) { // passou pelo meio indo para a esquerda
                double t = (i + lastX / (lastX - c.x)) * DT;
                if (firstCross < 0) {
                    firstCross = t;
                } else if (period < 0) {
                    period = t - firstCross;
                }
                crossings++;
            }
            lastX = c.x;
        }
        double book = 2 * Math.PI * Math.sqrt(length / G) * (1 + angle * angle / 16);
        assertTrue(period > 0, "o pendulo devia balancar");
        assertEquals(book, period, book * 0.05, "periodo do pendulo");
        assertTrue(maxStretch < 0.08, "o cabo nao estica: " + maxStretch);
    }

    @Test
    void slackRopeLetsItFallThenHolds() {
        CollisionWorld w = new CollisionWorld(SKY);
        Vector3d top = new Vector3d(0, 20, 0);
        RigidBody bob = block(new Vector3d(0, 19, 0)); // centro 1 m abaixo do ponto, cabo de 3 m
        int id = w.add(bob, cube());
        w.addJoint(Joint.rope(0, top, id, CENTER, 3.0, 0.0));
        for (int i = 0; i < 6; i++) { // 0,3 s: ainda frouxo, cai livre
            bob.applyGravity(1);
            w.step(DT);
        }
        assertEquals(-G * 0.3, bob.velocity().y(), 0.15, "frouxo, o cabo nao segura");
        for (int i = 0; i < 200; i++) {
            bob.applyGravity(1);
            w.step(DT);
        }
        assertEquals(3.0, center(bob).distance(top), 0.06, "esticado, segura no comprimento");
        assertTrue(bob.velocity().length() < 0.2, "parado: " + bob.velocity().length());
    }

    @Test
    void springOscillatesAtSqrtKOverM() {
        CollisionWorld w = new CollisionWorld(SKY);
        Vector3d top = new Vector3d(0, 20, 0);
        double k = 20_000;
        RigidBody bob = block(new Vector3d(0, 20 - 2.0, 0));
        int id = w.add(bob, cube());
        w.addJoint(Joint.spring(0, top, id, CENTER, 2.0, k, 0.0, 0.0));
        double m = bob.massKg();
        double lastV = 0;
        double first = -1;
        double period = -1;
        double low = 99;
        for (int i = 0; i < 300; i++) {
            bob.applyGravity(1);
            w.step(DT);
            double v = bob.velocity().y();
            low = Math.min(low, center(bob).y);
            if (lastV < 0 && v >= 0) { // ponto mais baixo
                double t = i * DT;
                if (first < 0) {
                    first = t;
                } else if (period < 0) {
                    period = t - first;
                }
            }
            lastV = v;
        }
        double book = 2 * Math.PI * Math.sqrt(m / k);
        assertEquals(book, period, book * 0.1, "periodo da mola");
        double stretch = m * G / k; // equilibrio; solta do repouso, desce ate o dobro
        assertEquals(20 - 2.0 - 2 * stretch, low, 0.15, "ponto mais baixo");
    }

    @Test
    void hitchDragsTheTrailer() {
        CollisionWorld w = new CollisionWorld(SKY);
        RigidBody car = block(new Vector3d(0, 20, 0));
        RigidBody trailer = block(new Vector3d(-2, 20, 0));
        int c = w.add(car, cube());
        int t = w.add(trailer, cube());
        w.addJoint(Joint.hitch(c, new Vector3d(0, 0.5, 0.5), t, new Vector3d(1.0, 0.5, 0.5), 0.0));
        for (int i = 0; i < 60; i++) { // o carro puxa com 5 kN para a frente, sem gravidade
            car.applyForce(new Vector3d(5000, 0, 0), center(car));
            w.step(DT);
        }
        Vector3d hitchCar = car.toWorld(new Vector3d(0, 0.5, 0.5), new Vector3d());
        Vector3d hitchTrailer = trailer.toWorld(new Vector3d(1.0, 0.5, 0.5), new Vector3d());
        assertTrue(hitchCar.distance(hitchTrailer) < 0.03, "o engate ficou junto: " + hitchCar.distance(hitchTrailer));
        assertEquals(5000.0 / (car.massKg() + trailer.massKg()) * 3.0, trailer.velocity().x(), 0.2, "o reboque anda com o carro: F = (m1 + m2) a");
    }

    @Test
    void overloadedRopeSnaps() {
        CollisionWorld w = new CollisionWorld(SKY);
        Vector3d top = new Vector3d(0, 20, 0);
        RigidBody bob = block(new Vector3d(0, 18, 0)); // pendurado esticado
        int id = w.add(bob, cube());
        Joint rope = Joint.rope(0, top, id, CENTER, 2.0, 0.5 * 700 * G); // aguenta metade do peso
        w.addJoint(rope);
        for (int i = 0; i < 40; i++) {
            bob.applyGravity(1);
            w.step(DT);
        }
        assertTrue(rope.broken(), "devia arrebentar");
        assertTrue(w.joints().isEmpty(), "arrebentado sai do mundo");
        assertTrue(bob.velocity().y() < -5.0, "e o bloco cai");
    }

    @Test
    void towBarPushesAndPulls() {
        CollisionWorld w = new CollisionWorld(SKY);
        RigidBody car = block(new Vector3d(0, 20, 0));
        RigidBody trailer = block(new Vector3d(-3, 20, 0));
        int c = w.add(car, cube());
        int t = w.add(trailer, cube());
        w.addJoint(Joint.rod(c, CENTER, t, CENTER, 3.0, 0.0));
        car.setVelocity(new Vector3d(-2, 0, 0)); // de re: a barra empurra o reboque
        for (int i = 0; i < 20; i++) {
            w.step(DT);
        }
        assertEquals(3.0, center(car).distance(center(trailer)), 0.05, "a barra nao encurta");
        assertEquals(car.velocity().x(), trailer.velocity().x(), 0.05, "os dois andam juntos");
        assertTrue(trailer.velocity().x() < -0.5, "empurrado para tras");
    }
}
