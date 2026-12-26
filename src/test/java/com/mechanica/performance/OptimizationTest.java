package com.mechanica.performance;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.NodeState;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.util.Stagger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Os atalhos dao o mesmo resultado que o caminho longo. */
class OptimizationTest {
    private static final double DT = 0.05;

    // ---------- tarefas espalhadas ----------

    @Test
    void periodicWorkIsSpreadAndKeepsItsInterval() {
        for (int interval : new int[] {1, 4, 8, 20}) {
            int[] perTick = new int[interval];
            for (int x = 0; x < 40; x++) {
                for (int z = 0; z < 25; z++) { // blocos lado a lado, com posicoes codificadas como no jogo
                    long seed = ((long) x << 38) | ((long) z << 12) | 64;
                    int last = -1;
                    for (int t = 0; t < 3 * interval; t++) {
                        if (Stagger.due(t, interval, seed)) {
                            assertTrue(last < 0 || t - last == interval);
                            last = t;
                            perTick[t % interval]++;
                        }
                    }
                }
            }
            for (int n : perTick) { // 3 voltas de 1000 blocos
                double fair = 3000.0 / interval;
                assertTrue(n > 0.6 * fair && n < 1.4 * fair, interval + ": " + n);
            }
        }
        assertTrue(Stagger.phase(-5, 7) >= 0);
    }

    // ---------- rede mecanica ----------

    private record Link(int a, int b, double ratio, double efficiency) {}

    private static NodeSpec spec(Random r, boolean source) {
        return (source ? NodeSpec.source(EngineSpec.STANDARD.torque(), 50_000, 1) : NodeSpec.passive()).withInertia(2 + r.nextInt(10))
                .withFriction(new Friction(r.nextDouble(), 0.02 * r.nextDouble()));
    }

    private static MechanicalNetwork build(List<NodeSpec> specs, List<Link> links) {
        MechanicalNetwork n = new MechanicalNetwork(1000);
        specs.forEach(n::addNode); // numerados a partir de 1
        links.forEach(l -> n.connect(l.a + 1, l.b + 1, l.ratio, l.efficiency));
        return n;
    }

    /** Uma rede que muda de carga e potencia muitas vezes termina igual a uma nova, feita ja com os valores finais. */
    @Test
    void retuningEqualsRebuilding() {
        Random r = new Random(58);
        for (int round = 0; round < 60; round++) {
            int size = 2 + r.nextInt(60);
            List<NodeSpec> specs = new ArrayList<>();
            List<Link> links = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                specs.add(spec(r, i % 20 == 0));
                if (i > 0) {
                    boolean gear = r.nextInt(6) == 0; // o resto e rigido, como numa linha de eixos
                    links.add(new Link(r.nextInt(i), i, gear ? 0.5 + r.nextDouble() : 1.0, gear ? 0.9 + 0.1 * r.nextDouble() : 1.0));
                }
            }
            MechanicalNetwork live = build(specs, links);
            for (int k = 0; k < 200; k++) {
                int i = r.nextInt(size);
                LoadProfile load = r.nextBoolean() ? null : new LoadProfile(20 * r.nextDouble(), r.nextDouble(), 0);
                specs.set(i, specs.get(i).withLoad(load));
                live.setLoad(i + 1, load);
                if (r.nextInt(5) == 0) {
                    double watts = 25_000.0 * r.nextInt(3);
                    specs.set(0, specs.get(0).withInputPower(watts));
                    live.setInputPower(1, watts);
                }
                live.advance(DT);
            }
            long topology = live.topologyVersion();
            live.setLoad(1, specs.get(0).load()); // obriga a resolver
            live.solve();
            assertEquals(topology, live.topologyVersion());
            MechanicalNetwork fresh = build(specs, links);
            fresh.solve();
            for (int i = 1; i <= size; i++) {
                NodeState a = live.state(i);
                NodeState b = fresh.state(i);
                assertEquals(b.status(), a.status());
                assertEquals(b.omega(), a.omega(), 1e-7 * (1 + Math.abs(b.omega())));
                assertEquals(b.shaftTorque(), a.shaftTorque(), 1e-6 * (1 + Math.abs(b.shaftTorque())));
            }
        }
    }

    /** Em regime, tudo o que entra sai: o atalho das pecas rigidas nao perde nem cria energia. */
    @Test
    void rigidPiecesConserveEnergy() {
        Random r = new Random(5);
        List<NodeSpec> specs = new ArrayList<>();
        List<Link> links = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            specs.add(spec(r, i % 100 == 0));
            if (i > 0) {
                links.add(new Link(i - 1, i, 1.0, i % 50 == 0 ? 0.95 : 1.0));
            }
        }
        MechanicalNetwork n = build(specs, links);
        n.solve();
        double net = 0.0;
        double moving = 0.0;
        for (int i = 1; i <= 300; i++) {
            net += n.state(i).powerWatts() - n.state(i).lossWatts();
            moving += Math.abs(n.state(i).powerWatts());
        }
        assertTrue(moving > 1000);
        assertEquals(0.0, net, 1e-6 * moving);
    }

    // ---------- colisao ----------

    private static final class Hills implements TerrainView {
        final boolean fast;

        Hills(boolean fast) {
            this.fast = fast;
        }

        private static int height(int x, int z) {
            return (int) Math.round(2 * Math.sin(0.4 * x) + 2 * Math.cos(0.3 * z));
        }

        @Override
        public boolean isLoaded(GridPos p) {
            return true;
        }

        @Override
        public CellShape shape(GridPos p) {
            return p.y() <= height(p.x(), p.z()) ? CellShape.FULL : CellShape.EMPTY;
        }

        @Override
        public boolean isOpen(GridPos min, GridPos max) {
            return fast && min.y() > 4;
        }
    }

    /** Cair, quicar e escorregar num morro: a mesma trajetoria, bit a bit, com e sem a resposta rapida de "so ar". */
    @Test
    void openAirShortcutDoesNotChangeTheFall() {
        List<List<BodyState>> runs = new ArrayList<>();
        for (boolean fast : new boolean[] {false, true}) {
            Map<GridPos, CellShape> cells = new HashMap<>();
            MassProperties.Accumulator mass = new MassProperties.Accumulator();
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 3; z++) {
                    cells.put(new GridPos(x, 0, z), CellShape.solid(Surface.DEFAULT));
                    mass.addBlock(700, x + 0.5, 0.5, z + 0.5);
                }
            }
            RigidBody body = new RigidBody(mass.build(), new BodyState(new Vector3d(0, 25, 0), new Quaterniond().fromAxisAngleRad(1, 0, 0, 0.4),
                    new Vector3d(3, 0, 1), new Vector3d(0.5, 1, 0)));
            CollisionWorld world = new CollisionWorld(new Hills(fast));
            world.add(body, new BodyShape(cells));
            List<BodyState> path = new ArrayList<>();
            for (int t = 0; t < 300; t++) {
                body.applyGravity(1);
                world.step(DT);
                path.add(body.state());
            }
            runs.add(path);
        }
        for (int t = 0; t < 300; t++) {
            assertEquals(0.0, runs.get(0).get(t).position().distance(runs.get(1).get(t).position()), 0.0);
        }
        assertTrue(runs.get(0).get(299).position().y < 8);
    }

    /** Um corpo parado e deixado em paz sem ninguem calcular o peso dele, e acorda se o chao sai de baixo. */
    @Test
    void aSleeperIsLeftAloneUntilTheGroundGoes() {
        boolean[] floor = {true};
        TerrainView ground = new TerrainView() {
            @Override
            public boolean isLoaded(GridPos p) {
                return true;
            }

            @Override
            public CellShape shape(GridPos p) {
                return p.y() < 0 && floor[0] ? CellShape.FULL : CellShape.EMPTY;
            }
        };
        MassProperties.Accumulator mass = new MassProperties.Accumulator();
        mass.addBlock(700, 0.5, 0.5, 0.5);
        RigidBody body = new RigidBody(mass.build(), new BodyState(new Vector3d(0.5, 0.5, 0.5), new Quaterniond(), new Vector3d(), new Vector3d()));
        CollisionWorld world = new CollisionWorld(ground);
        int id = world.add(body, new BodyShape(Map.of(new GridPos(0, 0, 0), CellShape.solid(Surface.DEFAULT))));
        int asleep = 0;
        for (int t = 0; t < 200; t++) {
            if (world.leaveAsleep(id)) {
                asleep++;
            } else {
                body.applyGravity(1);
            }
            world.step(DT);
        }
        assertTrue(asleep > 150, "dormiu " + asleep);
        assertEquals(0.5, body.position().y(), 0.02);
        floor[0] = false;
        world.onTerrainChanged(new GridPos(0, -1, 0));
        for (int t = 0; t < 60; t++) {
            if (!world.leaveAsleep(id)) {
                body.applyGravity(1);
            }
            world.step(DT);
        }
        assertTrue(body.position().y() < -2.0, "" + body.position());
    }
}
