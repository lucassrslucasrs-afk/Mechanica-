package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.sync.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class StructureSyncTest {
    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    /** Movimento circular com giro: 5 m de raio, 1 rad/s. */
    private static BodyState orbit(double tick) {
        double t = tick * 0.05;
        return new BodyState(v(5 * Math.cos(t), 64, 5 * Math.sin(t)), new Quaterniond().fromAxisAngleRad(0, 1, 0, -t),
                v(-5 * Math.sin(t), 0, 5 * Math.cos(t)), v(0, -1, 0));
    }

    @Test
    void movementIsSmoothUnderJitterAndLoss() {
        Random r = new Random(30);
        PoseInterpolator p = new PoseInterpolator();
        Map<Integer, List<Long>> arrivals = new HashMap<>();
        for (long s = 0; s < 400; s++) {
            if (r.nextInt(20) > 0) { // 5% perdidos
                arrivals.computeIfAbsent((int) s + r.nextInt(3), k -> new java.util.ArrayList<>()).add(s);
            }
        }
        BodyState last = null;
        for (int c = 0; c < 400; c++) {
            for (long s : arrivals.getOrDefault(c, List.of())) {
                p.add(s, orbit(s));
            }
            if (!p.ready()) {
                continue;
            }
            BodyState now = p.tick();
            if (last != null && c > 40) {
                double step = now.position().distance(last.position());
                assertTrue(step > 0.15 && step < 0.35, "tick " + c + ": passo de " + step); // ideal 0,25
                assertEquals(5, Math.hypot(now.position().x, now.position().z), 0.05);
            }
            last = now;
        }
        assertTrue(last.position().distance(orbit(399).position()) < 5 * 0.05 * 7); // poucos ticks de atraso
    }

    /** Rede ruim: cada pose atrasa de 0 a 4 ticks e as vezes chegam varias juntas. O passo quase nao muda, depois de se ajustar. */
    @Test
    void aBadNetworkOnlyAddsDelay() {
        for (int seed = 0; seed < 20; seed++) {
            Random r = new Random(seed);
            PoseInterpolator p = new PoseInterpolator();
            Map<Integer, List<Long>> arrivals = new HashMap<>();
            for (long s = 0; s < 1200; s++) {
                arrivals.computeIfAbsent((int) s + 3 + r.nextInt(5), k -> new java.util.ArrayList<>()).add(s);
            }
            Vector3d last = null;
            for (int c = 3; c < 1200; c++) {
                for (long s : arrivals.getOrDefault(c, List.of())) {
                    p.add(s, new BodyState(v(s, 0, 0), new Quaterniond(), v(20, 0, 0), v(0, 0, 0)));
                }
                if (!p.ready()) {
                    continue;
                }
                Vector3d now = new Vector3d(p.tick().position());
                if (last != null && c > 200) {
                    assertEquals(1.0, now.x - last.x, 0.08, "semente " + seed + ", tick " + c);
                    assertTrue(c - now.x < 15, "atraso de " + (c - now.x) + " ticks");
                }
                last = now;
            }
        }
    }

    /** Depois de muito tempo parado, sair andando nao da tranco: o silencio nao conta como atraso. */
    @Test
    void restIsNotLag() {
        PoseInterpolator p = new PoseInterpolator();
        Vector3d last = null;
        for (int c = 0; c < 700; c++) {
            double x = Math.max(0, c - 500);
            if (c >= 500 || c % 60 == 0) {
                p.add(c, new BodyState(v(x, 0, 0), new Quaterniond(), v(c >= 500 ? 20 : 0, 0, 0), v(0, 0, 0)));
            }
            Vector3d now = new Vector3d(p.tick().position());
            if (c > 510) {
                assertEquals(1.0, now.x - last.x, 0.05, "tick " + c);
                assertTrue(x - now.x < 4, "atraso de " + (x - now.x));
            }
            last = now;
        }
    }

    @Test
    void aSilentServerStopsTheMotionAndRestIsExact() {
        PoseInterpolator p = new PoseInterpolator();
        for (long s = 0; s <= 10; s++) {
            p.add(s, new BodyState(v(s, 0, 0), new Quaterniond(), v(20, 0, 0), v(0, 0, 0)));
        }
        BodyState b = null;
        for (int i = 0; i < 100; i++) {
            b = p.tick();
        }
        assertTrue(b.position().x > 10 && b.position().x <= 13.01, "" + b.position().x);
        PoseInterpolator q = new PoseInterpolator();
        q.add(0, new BodyState(v(0, 0, 0), new Quaterniond(), v(1, 0, 0), v(0, 0, 0)));
        q.add(5, BodyState.atRest(v(0.2, 0, 0)));
        for (int i = 0; i < 50; i++) {
            b = q.tick();
        }
        assertEquals(0.2, b.position().x, 1e-12);
    }

    @Test
    void teleportsDoNotSweepAcrossTheMap() {
        PoseInterpolator p = new PoseInterpolator();
        p.add(0, BodyState.atRest(v(0, 0, 0)));
        p.add(10, BodyState.atRest(v(1000, 0, 0)));
        for (int i = 0; i < 30; i++) {
            double x = p.tick().position().x;
            assertTrue(x == 0 || x == 1000);
        }
        assertEquals(1000, p.tick().position().x, 0);
        p.add(3, BodyState.atRest(v(5, 0, 0))); // atrasada: ignorada
        assertEquals(1000, p.tick().position().x, 0);
    }

    @Test
    void theServerOnlySendsWhatMatters() {
        PoseSender s = new PoseSender();
        BodyState rest = BodyState.atRest(v(1, 2, 3));
        int sent = 0;
        for (int t = 0; t < 600; t++) {
            sent += s.shouldSend(t, rest) ? 1 : 0;
        }
        assertEquals(10, sent);
        BodyState moving = new BodyState(v(1.5, 2, 3), new Quaterniond(), v(1, 0, 0), v(0, 0, 0));
        assertTrue(s.shouldSend(601, moving));
        assertTrue(s.shouldSend(602, BodyState.atRest(v(1.5, 2, 3)))); // parou no mesmo lugar: precisa avisar
        assertFalse(s.shouldSend(603, BodyState.atRest(v(1.5, 2, 3))));
    }

    @Test
    void largeDataIsSplitAndJoinedInAnyOrder() throws Exception {
        Random r = new Random(1);
        for (int size : new int[] {0, 1, DataParts.PART_BYTES, DataParts.PART_BYTES + 1, 3_000_000}) {
            byte[] data = new byte[size];
            r.nextBytes(data);
            List<DataParts.Part> parts = new java.util.ArrayList<>(DataParts.split(data));
            Collections.shuffle(parts, r);
            DataParts in = new DataParts();
            byte[] out = null;
            for (DataParts.Part p : parts) {
                assertNull(out);
                out = in.accept(p);
            }
            assertTrue(Arrays.equals(data, out));
        }
        DataParts in = new DataParts();
        assertThrows(DataCorruptionException.class, () -> in.accept(new DataParts.Part(0, 1_000_000, new byte[0])));
        assertThrows(DataCorruptionException.class, () -> in.accept(new DataParts.Part(2, 2, new byte[0])));
        assertThrows(DataCorruptionException.class, () -> in.accept(new DataParts.Part(-1, 2, new byte[0])));
        assertThrows(IllegalArgumentException.class, () -> DataParts.split(new byte[DataParts.PART_BYTES * DataParts.MAX_PARTS + 1]));
    }

    @Test
    void throttleKeepsTheAverageWithinBudget() {
        StepThrottle t = new StepThrottle();
        double total = 0;
        int steps = 0;
        for (int i = 0; i < 1000; i++) {
            if (t.ready(10)) {
                steps++;
                total += 25;
                t.spent(25, 10);
            }
        }
        assertTrue(total / 1000 <= 10.1, "" + total / 1000);
        assertTrue(steps > 300);
        t.spent(5000, 10); // um pico isolado pausa por poucos ticks
        int pause = 0;
        while (!t.ready(10)) {
            pause++;
        }
        assertTrue(pause <= 5);
        t.spent(3, 10);
        assertTrue(t.ready(10));
    }

    // ---------- passageiros ----------

    private static StructureReplica deck(BodyState s) {
        Map<GridPos, CellShape> cells = new HashMap<>();
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                cells.put(new GridPos(x, 0, z), CellShape.FULL);
                m.addBlock(700, x + 0.5, 0.5, z + 0.5);
            }
        }
        return new StructureReplica(new BodyShape(cells), m.build(), s);
    }

    @Test
    void ridersFollowTheStructureThroughTurnsAndCanWalkOnIt() {
        StructureReplica s = deck(new BodyState(v(0, 10, 0), new Quaterniond(), v(0, 0, 0), v(0, 0, 0)));
        Rider rider = new Rider();
        Vector3d p = v(2, 10.5 + 0.9, 1);
        double angle = 0;
        p = rider.tick(List.of(s), p, new Vector3d(p).add(0, -0.08, 0), 0.6, 1.8).center(); // pisa antes de partir
        for (int i = 0; i < 200; i++) {
            angle += 0.02;
            s.advance(new BodyState(v(0.3 * (i + 1), 10 + 0.02 * (i + 1), 0), new Quaterniond().fromAxisAngleRad(0, 1, 0, angle), v(6, 0.4, 0), v(0, 0.4, 0)));
            Rider.Result r = rider.tick(List.of(s), p, new Vector3d(p).add(0, -0.08, 0), 0.6, 1.8); // gravidade do jogo
            assertTrue(r.onGround(), "caiu no tick " + i);
            p = r.center();
        }
        // o mesmo ponto do conves, depois de 60 m e 4 radianos
        Vector3d local = s.current().toLocal(p, new Vector3d());
        assertEquals(4.5 + 2, local.x, 1e-3);
        assertEquals(4.5 + 1, local.z, 1e-3);
        assertEquals(1 + 0.9, local.y, 0.01);
        assertSame(s, rider.support());
        // andar relativo ao conves
        for (int i = 0; i < 10; i++) {
            s.advance(s.state());
            p = rider.tick(List.of(s), p, new Vector3d(p).add(0.1, -0.08, 0), 0.6, 1.8).center();
        }
        assertEquals(6.5 + Math.cos(angle), s.current().toLocal(p, new Vector3d()).x, 0.07);
        // pular solta
        Rider.Result jump = rider.tick(List.of(s), p, new Vector3d(p).add(0, 0.42, 0), 0.6, 1.8);
        assertFalse(jump.onGround());
        assertNull(rider.support());
    }

    @Test
    void distantStructuresDoNotInterfere() {
        StructureReplica s = deck(BodyState.atRest(v(0, 10, 0)));
        Rider.Result r = new Rider().tick(List.of(s), v(100, 10, 0), v(100.2, 9.9, 0), 0.6, 1.8);
        assertFalse(r.changed());
        assertFalse(r.onGround());
        assertTrue(s.halfExtents().distance(v(4.5, 0.5, 4.5)) < 1e-9);
    }
}
