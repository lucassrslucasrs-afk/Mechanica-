package com.mechanica.structures.hand;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class HandGripTest {
    private static final double DT = 0.05;
    private static final TerrainView FLOOR = new TerrainView() {
        @Override
        public boolean isLoaded(GridPos p) {
            return true;
        }

        @Override
        public CellShape shape(GridPos p) {
            return p.y() < 0 ? CellShape.FULL : CellShape.EMPTY;
        }
    };
    /** Olho de quem esta em pe a dois metros do corpo, olhando para ele. */
    private static final Vector3d EYE = new Vector3d(0.0, 1.62, 2.5);

    /** Cubo no chao, na origem, com a pessoa do lado +Z. */
    private static final class Scene {
        final RigidBody body;
        final CollisionWorld world = new CollisionWorld(FLOOR);
        final int id;

        Scene(int side, double density) {
            Map<GridPos, CellShape> cells = new HashMap<>();
            MassProperties.Accumulator mass = new MassProperties.Accumulator();
            for (int x = 0; x < side; x++) {
                for (int y = 0; y < side; y++) {
                    for (int z = 0; z < side; z++) {
                        cells.put(new GridPos(x, y, z), CellShape.solid(Surface.DEFAULT));
                        mass.addBlock(density, x + 0.5, y + 0.5, z + 0.5);
                    }
                }
            }
            body = new RigidBody(mass.build(), new BodyState(new Vector3d(0.0, 0.5 * side, 0.5 - 0.5 * side), new Quaterniond(), new Vector3d(), new Vector3d()));
            id = world.add(body, new BodyShape(cells));
            run(null, null, null, 20);
        }

        /** @return falso se a mao escapou */
        boolean run(HandGrip grip, Vector3d eye, Vector3d look, int ticks) {
            for (int i = 0; i < ticks; i++) {
                body.applyGravity(1.0);
                if (grip != null) {
                    if (!grip.pull(body, eye, look, 1)) {
                        return false;
                    }
                    world.wake(id);
                }
                world.step(DT);
            }
            return true;
        }
    }

    private static Vector3d toward(Vector3d from, Vector3d to) {
        return new Vector3d(to).sub(from).normalize();
    }

    /** Segura a face da frente e depois olha para cima. */
    @Test
    void lightThingsAreLifted() {
        Scene s = new Scene(1, 70);
        Vector3d point = new Vector3d(0.0, 0.5, 0.5);
        HandGrip grip = new HandGrip(s.body, point, EYE.distance(point));
        assertTrue(s.run(grip, EYE, toward(EYE, point), 20));
        Vector3d up = toward(EYE, new Vector3d(0.0, 1.9, 0.5));
        for (int i = 0; i <= 20; i++) { // vira a cabeca aos poucos
            double t = i / 20.0;
            assertTrue(s.run(grip, EYE, toward(EYE, new Vector3d(0.0, 0.5 + 1.4 * t, 0.5)), 1), "escapou em " + t);
        }
        assertTrue(s.run(grip, EYE, up, 60));
        assertTrue(s.body.position().y() > 1.4, "ficou em " + s.body.position());
        assertTrue(s.body.velocity().length() < 0.2, "balanca a " + s.body.velocity().length());
    }

    /** Pedra de 260 kg: sai do lugar andando para tras com ela, mas nao do chao. */
    @Test
    void heavyThingsAreDragged() {
        Scene s = new Scene(1, 260);
        Vector3d point = new Vector3d(0.0, 0.9, 0.5);
        Vector3d eye = new Vector3d(EYE);
        Vector3d look = toward(eye, point);
        HandGrip grip = new HandGrip(s.body, point, eye.distance(point));
        for (int i = 0; i < 100; i++) {
            eye.z += 0.02;
            assertTrue(s.run(grip, eye, look, 1), "escapou em " + s.body.position());
        }
        assertTrue(s.body.position().z() > 1.0, "andou ate " + s.body.position());
        assertTrue(s.body.position().y() < 0.75, "subiu a " + s.body.position().y());
    }

    /** Uma pedra de 350 kg que uma pessoa so arrasta sobe com duas, uma de cada lado, sem balancar. */
    @Test
    void twoPeopleLiftTwiceAsMuch() {
        Scene s = new Scene(1, 350);
        Vector3d other = new Vector3d(0.0, 1.62, -2.5);
        HandGrip a = new HandGrip(s.body, new Vector3d(0.0, 0.5, 0.5), EYE.distance(new Vector3d(0.0, 0.5, 0.5)));
        HandGrip b = new HandGrip(s.body, new Vector3d(0.0, 0.5, -0.5), other.distance(new Vector3d(0.0, 0.5, -0.5)));
        for (int i = 0; i < 140; i++) {
            Vector3d to = new Vector3d(0.0, 0.5 + 1.2 * Math.min(1.0, i / 60.0), 0.0);
            s.body.applyGravity(1.0);
            assertTrue(a.pull(s.body, EYE, toward(EYE, to), 2) && b.pull(s.body, other, toward(other, to), 2), "escapou em " + i);
            s.world.wake(s.id);
            s.world.step(DT);
        }
        assertTrue(s.body.position().y() > 1.2, "ficou em " + s.body.position());
        assertTrue(s.body.velocity().length() < 0.2, "balanca a " + s.body.velocity().length());
    }

    @Test
    void hugeThingsStayPut() {
        Scene s = new Scene(3, 370); // 10 toneladas
        Vector3d before = new Vector3d(s.body.position());
        Vector3d point = new Vector3d(0.0, 1.5, 0.5);
        s.run(new HandGrip(s.body, point, 2.0), EYE, toward(EYE, new Vector3d(1.0, 1.5, 0.5)), 60);
        HandGrip.shove(s.body, point, new Vector3d(0.0, 0.0, -1.0));
        s.run(null, null, null, 40);
        assertTrue(before.distance(s.body.position()) < 0.05, "andou ate " + s.body.position());
    }

    @Test
    void theHandSlipsWhenTheThingIsFar() {
        Scene s = new Scene(1, 260);
        Vector3d point = new Vector3d(0.0, 0.5, 0.5);
        HandGrip grip = new HandGrip(s.body, point, EYE.distance(point));
        assertFalse(s.run(grip, EYE, new Vector3d(0.0, 1.0, 0.0), 1));
    }

    /** Andar para cima do que se segura dobra o braco: continua empurrando, sem largar. */
    @Test
    void walkingIntoItKeepsPushing() {
        Scene s = new Scene(1, 260);
        Vector3d point = new Vector3d(0.0, 0.9, 0.5);
        Vector3d eye = new Vector3d(0.0, 1.62, 3.4);
        Vector3d look = toward(eye, point);
        HandGrip grip = new HandGrip(s.body, point, eye.distance(point));
        double start = s.body.position().z();
        for (int i = 0; i < 120; i++) {
            eye.z = Math.max(eye.z - 0.2, s.body.position().z() + 0.9); // anda depressa ate encostar
            assertTrue(s.run(grip, eye, look, 1), "escapou em " + s.body.position());
        }
        assertTrue(s.body.position().z() < start - 1.0, "andou ate " + s.body.position());
    }

    /** O empurrao joga o leve sem virar canhao, e o pesado quase nao sente. */
    @Test
    void aShoveDependsOnTheWeight() {
        Vector3d look = new Vector3d(0.0, 0.0, -1.0);
        double[] speeds = new double[3];
        double[] densities = {10, 100, 1000};
        for (int i = 0; i < speeds.length; i++) {
            Scene s = new Scene(1, densities[i]);
            HandGrip.shove(s.body, new Vector3d(0.0, 0.5, 0.5), look);
            speeds[i] = s.body.velocity().length();
        }
        assertEquals(5.0, speeds[0], 0.1);
        assertEquals(2.5, speeds[1], 0.1);
        assertEquals(0.25, speeds[2], 0.05);
    }
}
