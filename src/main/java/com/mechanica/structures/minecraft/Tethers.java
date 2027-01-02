package com.mechanica.structures.minecraft;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.CollisionWorld;
import com.mechanica.physics.collision.Joint;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.joml.Vector3d;

/**
 * As ligacoes de um mundo em funcionamento: para cada cabo, barra ou mola com pelo menos uma ponta numa estrutura montada,
 * uma {@link Joint} no mundo de colisao. Tambem muda as pontas de lugar quando uma estrutura e montada ou desmontada.
 */
final class Tethers {
    /** O que as ligacoes precisam saber de uma estrutura montada. */
    record Body(int id, RigidBody body, Function<GridPos, Vector3d> center, Set<GridPos> parts) {}

    /** Onde as ligacoes ficam guardadas. */
    interface Store {
        List<Tether> all();

        Tether get(UUID id);

        /** Troca sem avisar os jogadores (so o comprimento mudou um pouco). */
        void replace(Tether t);

        void put(Tether t);

        void remove(UUID id);
    }

    private final CollisionWorld collisions;
    private final Store data;
    private final Function<UUID, Body> bodies;
    private final Map<UUID, Joint> joints = new HashMap<>();
    /** Ligacoes que arrebentaram neste passo: quem chama derruba o item. */
    private final List<Tether> snapped = new ArrayList<>();

    Tethers(CollisionWorld collisions, Store data, Function<UUID, Body> bodies) {
        this.collisions = collisions;
        this.data = data;
        this.bodies = bodies;
    }

    /** Antes do passo de fisica: cria as juntas que faltam, tira as que nao valem mais, acerta o comprimento. */
    void sync() {
        for (Tether t : data.all()) {
            Joint j = joints.get(t.id());
            if (j != null && !collisions.joints().contains(j)) { // a estrutura saiu do mundo de colisao
                joints.remove(t.id());
                j = null;
            }
            if (j == null) {
                j = make(t);
                if (j != null) {
                    joints.put(t.id(), j);
                    collisions.addJoint(j);
                }
            } else if (Math.abs(j.length() - t.length()) > 1.0e-6) {
                j.setLength(t.length());
                collisions.wake(j.bodyB());
                if (j.bodyA() != 0) {
                    collisions.wake(j.bodyA());
                }
            }
        }
        joints.keySet().removeIf(id -> {
            if (data.get(id) == null) {
                collisions.removeJoint(joints.get(id));
                return true;
            }
            return false;
        });
    }

    /** Depois do passo: as que arrebentaram saem. */
    List<Tether> afterStep() {
        snapped.clear();
        for (Map.Entry<UUID, Joint> e : new HashMap<>(joints).entrySet()) {
            if (e.getValue().broken()) {
                Tether t = data.get(e.getKey());
                joints.remove(e.getKey());
                if (t != null) {
                    snapped.add(t);
                    data.remove(t.id());
                }
            }
        }
        return snapped;
    }

    /** Tracao na ligacao agora (N), ou 0 se ela nao tem junta (as duas pontas no mundo). */
    double force(UUID tether) {
        Joint j = joints.get(tether);
        return j == null ? 0.0 : j.force();
    }

    private static Vector3d blockCenter(GridPos p) {
        return new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5);
    }

    /** A junta de uma ligacao: a ponta B sempre numa estrutura; A numa estrutura ou no mundo. */
    private Joint make(Tether t) {
        Tether.End a = t.a();
        Tether.End b = t.b();
        if (b.inWorld() && !a.inWorld()) {
            Tether.End s = a;
            a = b;
            b = s;
        }
        if (b.inWorld()) {
            return null; // as duas no mundo: nada se mexe
        }
        Body bb = bodies.apply(b.structure());
        Body ba = a.inWorld() ? null : bodies.apply(a.structure());
        if (bb == null || !bb.parts().contains(b.pos()) || (!a.inWorld() && (ba == null || !ba.parts().contains(a.pos())))) {
            return null; // estrutura ainda nao carregou, ou a peca sumiu
        }
        Vector3d localB = bb.body().toLocal(bb.center().apply(b.pos()), new Vector3d());
        Vector3d anchorA = a.inWorld() ? blockCenter(a.pos()) : ba.body().toLocal(ba.center().apply(a.pos()), new Vector3d());
        int idA = a.inWorld() ? 0 : ba.id();
        TetherKind k = t.kind();
        return switch (k) {
            case CABLE, ROPE -> Joint.rope(idA, anchorA, bb.id(), localB, t.length(), k.breakingForce());
            case TOW_BAR -> Joint.rod(idA, anchorA, bb.id(), localB, t.length(), k.breakingForce());
            case SPRING -> Joint.spring(idA, anchorA, bb.id(), localB, t.length(), k.stiffness(), k.damping(), k.breakingForce());
        };
    }

    /** Montou: pontas nos blocos que foram com a estrutura passam a ser da estrutura. */
    void assembled(UUID structure, GridPos seed, Set<GridPos> parts) {
        for (Tether t : data.all()) {
            Tether.End a = into(t.a(), structure, seed, parts);
            Tether.End b = into(t.b(), structure, seed, parts);
            if (a != t.a() || b != t.b()) {
                data.put(t.withEnds(a, b));
            }
        }
    }

    private static Tether.End into(Tether.End e, UUID structure, GridPos seed, Set<GridPos> parts) {
        if (!e.inWorld()) {
            return e;
        }
        GridPos local = new GridPos(e.pos().x() - seed.x(), e.pos().y() - seed.y(), e.pos().z() - seed.z());
        return parts.contains(local) ? new Tether.End(structure, local) : e;
    }

    /** Desmontou (inteira ou em parte): as pontas dos blocos que voltaram ao mundo passam a ser do mundo. */
    void placed(UUID structure, GridPos origin, QuarterTurn turn, Set<GridPos> stillAssembled) {
        for (Tether t : data.all()) {
            Tether.End a = out(t.a(), structure, origin, turn, stillAssembled);
            Tether.End b = out(t.b(), structure, origin, turn, stillAssembled);
            if (a != t.a() || b != t.b()) {
                data.put(t.withEnds(a, b));
            }
        }
        joints.values().forEach(collisions::removeJoint); // refeitas no proximo passo, com as pontas novas
        joints.clear();
    }

    private static Tether.End out(Tether.End e, UUID structure, GridPos origin, QuarterTurn turn, Set<GridPos> stillAssembled) {
        if (e.inWorld() || !e.structure().equals(structure) || stillAssembled.contains(e.pos())) {
            return e;
        }
        GridPos p = turn.rotate(e.pos());
        return Tether.End.world(new GridPos(p.x() + origin.x(), p.y() + origin.y(), p.z() + origin.z()));
    }
}
