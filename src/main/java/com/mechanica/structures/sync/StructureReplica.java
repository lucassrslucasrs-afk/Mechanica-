package com.mechanica.structures.sync;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.Limbs;
import java.util.ArrayList;
import java.util.List;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Forma e pose de uma estrutura neste tick e no anterior. Existe nos dois lados; no cliente segue o que ele mostra. */
public final class StructureReplica {
    private final BodyShape shape;
    private final MassProperties mass;
    private BodyState previousState;
    private BodyState state;
    private RigidBody previous;
    private RigidBody current;
    /** Nulo se ela nao se dobra. */
    private final Limbs limbs;
    private final List<BodyShape> shapes;
    private List<RigidBody> before;
    private List<RigidBody> now;

    /** Os pontos de cada parte sao dados na grade de blocos: o lugar da massa dela nao importa aqui. */
    private static final MassProperties ANY = MassProperties.box(1.0, new Vector3d(), 1.0, 1.0, 1.0);

    /** Uma parte que se move inteira. */
    public record Part(RigidBody current, RigidBody previous, BodyShape shape) {}

    public StructureReplica(BodyShape shape, MassProperties mass, BodyState state) {
        this(shape, mass, state, null, List.of());
    }

    /** @param shapes forma de cada parte */
    public StructureReplica(BodyShape shape, MassProperties mass, BodyState state, Limbs limbs, List<BodyShape> shapes) {
        this.limbs = limbs == null || limbs.size() == 1 ? null : limbs;
        this.shapes = List.copyOf(shapes);
        this.shape = shape;
        this.mass = mass;
        this.state = state;
        this.current = new RigidBody(mass, state);
        this.previous = current;
        this.previousState = state;
        this.now = pose();
        this.before = now;
    }

    /** Corpo de cada parte, na pose e nos angulos de agora. */
    private List<RigidBody> pose() {
        if (limbs == null) {
            return List.of(current);
        }
        List<RigidBody> out = new ArrayList<>(List.of(current));
        for (int i = 1; i < limbs.size(); i++) {
            out.add(new RigidBody(ANY, new BodyState(current.toWorld(limbs.shift(i), new Vector3d()), new Quaterniond(current.orientation()).mul(limbs.turn(i)).normalize(), new Vector3d(), new Vector3d())));
        }
        return out;
    }

    /** Nulo se ela nao se dobra. */
    public Limbs limbs() {
        return limbs;
    }

    public int parts() {
        return now.size();
    }

    public Part part(int i) {
        return new Part(now.get(i), before.get(i), limbs == null ? shape : shapes.get(i));
    }

    /** Corpo que leva um bloco. */
    public RigidBody bodyAt(GridPos block) {
        return limbs == null ? current : now.get(limbs.limbOf(block));
    }

    public RigidBody previousAt(GridPos block) {
        return limbs == null ? previous : before.get(limbs.limbOf(block));
    }

    /** O ponto da grade da parte principal que esta onde este ponto de outra parte esta agora. */
    public Vector3d toMain(int part, Vector3dc local) {
        return part == 0 ? new Vector3d(local) : limbs.place(part, local, new Vector3d());
    }

    /** Passa para a pose do proximo tick. */
    public void advance(BodyState next) {
        previousState = state;
        previous = current;
        state = next;
        current = new RigidBody(mass, next);
        before = now;
        now = pose();
    }

    public BodyShape shape() {
        return shape;
    }

    public MassProperties mass() {
        return mass;
    }

    public BodyState state() {
        return state;
    }

    /** Corpo na pose atual, para consultas; mexer nele nao afeta a simulacao. */
    public RigidBody current() {
        return current;
    }

    public RigidBody previous() {
        return previous;
    }

    /** Pose entre o tick anterior e o atual, para desenhar. */
    public BodyState rendered(double partialTick) {
        return PoseInterpolator.mix(previousState, state, partialTick);
    }

    /** Meias larguras da caixa alinhada ao mundo que contem a estrutura, em torno do centro de massa. */
    public Vector3d halfExtents() {
        GridBox g = shape.bounds();
        Vector3d half = new Vector3d();
        for (int k = 1; k < parts(); k++) {
            GridBox b = shapes.get(k).bounds();
            for (int i = 0; i < 8; i++) {
                Vector3d corner = now.get(k).toWorld(new Vector3d((i & 1) == 0 ? b.min().x() : b.max().x() + 1,
                        (i & 2) == 0 ? b.min().y() : b.max().y() + 1, (i & 4) == 0 ? b.min().z() : b.max().z() + 1), new Vector3d()).sub(current.position());
                half.set(Math.max(half.x, Math.abs(corner.x)), Math.max(half.y, Math.abs(corner.y)), Math.max(half.z, Math.abs(corner.z)));
            }
        }
        for (int i = 0; i < 8; i++) {
            Vector3d corner = current.toWorld(new Vector3d((i & 1) == 0 ? g.min().x() : g.max().x() + 1,
                    (i & 2) == 0 ? g.min().y() : g.max().y() + 1, (i & 4) == 0 ? g.min().z() : g.max().z() + 1), new Vector3d());
            corner.sub(current.position());
            half.set(Math.max(half.x, Math.abs(corner.x)), Math.max(half.y, Math.abs(corner.y)), Math.max(half.z, Math.abs(corner.z)));
        }
        return half;
    }
}
