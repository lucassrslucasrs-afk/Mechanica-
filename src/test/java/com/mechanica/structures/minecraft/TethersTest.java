package com.mechanica.structures.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.physics.Constants;
import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.physics.collision.CellShape;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.Surface;
import com.mechanica.physics.collision.TerrainView;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.tether.Reel;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** As ligacoes do mundo: viram juntas, seguram o peso, o guincho ica, arrebentam e mudam de dono ao montar e desmontar. */
class TethersTest {
    private static final double DT = 0.05;
    private static final GridPos BLOCK = new GridPos(0, 0, 0);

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

    static final class Memory implements Tethers.Store {
        final Map<UUID, Tether> map = new LinkedHashMap<>();
        int changes;

        @Override
        public List<Tether> all() {
            return new ArrayList<>(map.values());
        }

        @Override
        public Tether get(UUID id) {
            return map.get(id);
        }

        @Override
        public void replace(Tether t) {
            map.put(t.id(), t);
        }

        @Override
        public void put(Tether t) {
            map.put(t.id(), t);
            changes++;
        }

        @Override
        public void remove(UUID id) {
            map.remove(id);
            changes++;
        }
    }

    private record Rig(CollisionWorld world, RigidBody body, int id, UUID structure, Memory store, Tethers tethers) {
        Vector3d center() {
            return body.toWorld(new Vector3d(0.5, 0.5, 0.5), new Vector3d());
        }

        void step() {
            tethers.sync();
            body.applyGravity(1.0);
            world.step(DT);
            tethers.afterStep();
        }
    }

    /** Um bloco de {@code kg} com o meio em (0.5, y, 0.5), pendurado num olhal do mundo em (0, top, 0). */
    private static Rig hang(double kg, double y, int top, TetherKind kind) {
        CollisionWorld w = new CollisionWorld(SKY);
        MassProperties.Accumulator m = new MassProperties.Accumulator();
        m.addBlock(kg, 0.5, 0.5, 0.5);
        RigidBody body = new RigidBody(m.build(), new BodyState(new Vector3d(0.5, y, 0.5), new Quaterniond(), new Vector3d(), new Vector3d()));
        int id = w.add(body, new BodyShape(Map.of(BLOCK, CellShape.solid(Surface.DEFAULT))));
        UUID s = UUID.randomUUID();
        Memory store = new Memory();
        Tethers tethers = new Tethers(w, store, u -> u.equals(s)
                ? new Tethers.Body(id, body, p -> body.toWorld(new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), new Vector3d()), Set.of(BLOCK))
                : null);
        Rig rig = new Rig(w, body, id, s, store, tethers);
        double length = top + 0.5 - rig.center().y;
        store.put(new Tether(UUID.randomUUID(), kind, Tether.End.world(new GridPos(0, top, 0)), new Tether.End(s, BLOCK), length));
        return rig;
    }

    @Test
    void cableFromTheGroundHoldsTheWeight() {
        Rig r = hang(500, 10, 14, TetherKind.CABLE);
        double y0 = r.center().y;
        for (int i = 0; i < 80; i++) {
            r.step();
        }
        Tether t = r.store.all().get(0);
        double weight = 500 * Constants.STANDARD_GRAVITY;
        assertEquals(y0, r.center().y, 0.05, "o cabo segura o bloco onde estava");
        assertEquals(weight, r.tethers.force(t.id()), 0.1 * weight, "a tracao e o peso");
    }

    @Test
    void windingTheReelLiftsTheLoad() {
        Rig r = hang(300, 10, 16, TetherKind.CABLE);
        for (int i = 0; i < 20; i++) {
            r.step();
        }
        double before = r.center().y;
        for (int i = 0; i < 100; i++) { // 5 s a 10 rad/s: 0,2 m × 10 × 5 = 10 m? nao, para no minimo
            Tether t = r.store.all().get(0);
            r.store.replace(t.withLength(Reel.wound(t.length(), 4.0, DT, t.kind().maxLength())));
            r.step();
        }
        double wound = 4.0 * Reel.RADIUS * 5.0; // 4 m
        assertEquals(before + wound, r.center().y, 0.15, "subiu o que o tambor enrolou");
    }

    @Test
    void springSettlesWhereKBalancesTheWeight() {
        Rig r = hang(1000, 10, 14, TetherKind.SPRING);
        for (int i = 0; i < 400; i++) {
            r.step();
        }
        double drop = 1000 * Constants.STANDARD_GRAVITY / TetherKind.SPRING.stiffness();
        Tether t = r.store.all().get(0);
        double stretch = (14.5 - r.center().y) - t.length();
        assertEquals(drop, stretch, 0.03, "esticou m·g/k");
    }

    @Test
    void tooHeavySnapsTheCable() {
        Rig r = hang(25000, 10, 14, TetherKind.CABLE); // 245 kN > 160 kN
        for (int i = 0; i < 10; i++) {
            r.step();
        }
        assertTrue(r.store.all().isEmpty(), "arrebentou e saiu");
        assertTrue(r.center().y < 9.0, "o bloco caiu");
    }

    @Test
    void endsFollowTheBlocksWhenAssembledAndPlaced() {
        Memory store = new Memory();
        Tethers t = new Tethers(new CollisionWorld(SKY), store, u -> null);
        UUID s = UUID.randomUUID();
        Tether link = new Tether(UUID.randomUUID(), TetherKind.CABLE, Tether.End.world(new GridPos(10, 5, 3)), Tether.End.world(new GridPos(0, 64, 0)), 5);
        store.put(link);
        t.assembled(s, new GridPos(8, 4, 2), Set.of(new GridPos(2, 1, 1), new GridPos(0, 0, 0)));
        Tether moved = store.get(link.id());
        assertEquals(new Tether.End(s, new GridPos(2, 1, 1)), moved.a(), "a ponta foi com o veiculo");
        assertTrue(moved.b().inWorld(), "a outra ficou no chao");
        t.placed(s, new GridPos(100, 70, 100), QuarterTurn.NONE, Set.of());
        assertEquals(Tether.End.world(new GridPos(102, 71, 101)), store.get(link.id()).a(), "desmontado, a ponta volta ao mundo onde o bloco ficou");
        assertNull(t.force(UUID.randomUUID()) == 0.0 ? null : "x");
    }
}
