package com.mechanica.physics.math;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Referencial (sistema de coordenadas) definido por posicao e orientacao em relacao ao seu pai (normalmente
 * o mundo). {@code toParent(local) = q·local + p}. Os valores sao copiados na construcao; o objeto e imutavel.
 */
public final class Frame {
    private final Vector3d position;
    private final Quaterniond orientation;

    public Frame(Vector3dc position, Quaterniondc orientation) {
        MathUtil.requireFinite(position, "position");
        if (!MathUtil.isFinite(orientation)) {
            throw new IllegalArgumentException("orientation nao finita");
        }
        this.position = new Vector3d(position);
        this.orientation = new Quaterniond(orientation).normalize();
    }

    public static Frame identity() {
        return new Frame(new Vector3d(), new Quaterniond());
    }

    public Vector3dc position() {
        return position;
    }

    public Quaterniondc orientation() {
        return orientation;
    }

    /** Ponto do referencial local para o pai. */
    public Vector3d toParent(Vector3dc local, Vector3d dest) {
        return orientation.transform(local, dest).add(position);
    }

    /** Ponto do pai para o referencial local. */
    public Vector3d toLocal(Vector3dc parent, Vector3d dest) {
        Vector3d d = new Vector3d(parent).sub(position);
        return new Quaterniond(orientation).conjugate().transform(d, dest);
    }

    /** Direcao (sem translacao) do local para o pai. */
    public Vector3d directionToParent(Vector3dc local, Vector3d dest) {
        return orientation.transform(local, dest);
    }

    /** Referencial filho (dado em coordenadas deste) expresso no pai deste: composicao. */
    public Frame compose(Frame childInThis) {
        Vector3d p = toParent(childInThis.position, new Vector3d());
        Quaterniond q = new Quaterniond(orientation).mul(childInThis.orientation);
        return new Frame(p, q);
    }

    /** Referencial inverso: o pai visto a partir deste. */
    public Frame inverse() {
        Quaterniond qi = new Quaterniond(orientation).conjugate();
        Vector3d p = qi.transform(new Vector3d(position).negate());
        return new Frame(p, qi);
    }
}
