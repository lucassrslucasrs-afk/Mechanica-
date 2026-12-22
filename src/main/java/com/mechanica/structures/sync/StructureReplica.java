package com.mechanica.structures.sync;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.collision.BodyShape;
import com.mechanica.structures.selection.GridBox;
import org.joml.Vector3d;

/** Forma e pose de uma estrutura neste tick e no anterior. Existe nos dois lados; no cliente segue o que ele mostra. */
public final class StructureReplica {
    private final BodyShape shape;
    private final MassProperties mass;
    private BodyState previousState;
    private BodyState state;
    private RigidBody previous;
    private RigidBody current;

    public StructureReplica(BodyShape shape, MassProperties mass, BodyState state) {
        this.shape = shape;
        this.mass = mass;
        this.state = state;
        this.current = new RigidBody(mass, state);
        this.previous = current;
        this.previousState = state;
    }

    /** Passa para a pose do proximo tick. */
    public void advance(BodyState next) {
        previousState = state;
        previous = current;
        state = next;
        current = new RigidBody(mass, next);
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
        for (int i = 0; i < 8; i++) {
            Vector3d corner = current.toWorld(new Vector3d((i & 1) == 0 ? g.min().x() : g.max().x() + 1,
                    (i & 2) == 0 ? g.min().y() : g.max().y() + 1, (i & 4) == 0 ? g.min().z() : g.max().z() + 1), new Vector3d());
            corner.sub(current.position());
            half.set(Math.max(half.x, Math.abs(corner.x)), Math.max(half.y, Math.abs(corner.y)), Math.max(half.z, Math.abs(corner.z)));
        }
        return half;
    }
}
