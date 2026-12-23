package com.mechanica.physics.aero;

import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Eixos do veiculo na grade local. Giros positivos (regra da mao direita): {@code right} levanta o nariz, {@code forward}
 * abaixa a asa direita, {@code down} vira o nariz para a direita.
 */
public record FlightAxes(Vector3dc forward, Vector3dc up) {
    public FlightAxes {
        if (Math.abs(forward.length() - 1.0) > 1.0e-6 || Math.abs(up.length() - 1.0) > 1.0e-6 || Math.abs(forward.dot(up)) > 1.0e-6) {
            throw new IllegalArgumentException("forward e up devem ser unitarios e perpendiculares");
        }
        forward = new Vector3d(forward);
        up = new Vector3d(up);
    }

    public Vector3d right() {
        return forward.cross(up, new Vector3d());
    }

    public Vector3d down() {
        return new Vector3d(up).negate();
    }

    /** Velocidades de arfagem, rolagem e guinada (rad/s), nessa ordem. */
    public Vector3d rates(RigidBody body) {
        Vector3d local = body.orientation().transformInverse(body.angularVelocity(), new Vector3d());
        return new Vector3d(local.dot(right()), local.dot(forward), local.dot(down()));
    }
}
