package com.mechanica.physics.body;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.math.MathUtil;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Posicao e movimento de um corpo, para salvar e sincronizar.
 *
 * @param position centro de massa no mundo (m)
 * @param orientation do referencial local para o mundo, unitaria
 * @param velocity do centro de massa (m/s)
 * @param angularVelocity no referencial do mundo (rad/s)
 */
public record BodyState(Vector3d position, Quaterniond orientation, Vector3d velocity, Vector3d angularVelocity) {
    /** Tamanho de {@link #toArray}. */
    public static final int VALUES = 13;
    /** Coordenada maxima aceita (m); a borda do mundo fica a 3e7. */
    public static final double MAX_COORDINATE = 1.0e8;
    private static final double UNIT_TOLERANCE = 1.0e-6;

    public BodyState {
        MathUtil.requireFinite(position, "position");
        MathUtil.requireFinite(velocity, "velocity");
        MathUtil.requireFinite(angularVelocity, "angularVelocity");
        if (!MathUtil.isFinite(orientation) || Math.abs(orientation.dot(orientation) - 1.0) > UNIT_TOLERANCE) {
            throw new IllegalArgumentException("Orientacao nao unitaria: " + orientation);
        }
        if (Math.max(Math.abs(position.x), Math.max(Math.abs(position.y), Math.abs(position.z))) > MAX_COORDINATE) {
            throw new IllegalArgumentException("Posicao fora do mundo: " + position);
        }
        position = new Vector3d(position);
        orientation = new Quaterniond(orientation).normalize();
        velocity = new Vector3d(velocity);
        angularVelocity = new Vector3d(angularVelocity);
    }

    /** Parado, com os eixos do corpo alinhados aos do mundo. */
    public static BodyState atRest(Vector3d position) {
        return new BodyState(position, new Quaterniond(), new Vector3d(), new Vector3d());
    }

    public double[] toArray() {
        return new double[] {position.x, position.y, position.z, orientation.x, orientation.y, orientation.z, orientation.w,
            velocity.x, velocity.y, velocity.z, angularVelocity.x, angularVelocity.y, angularVelocity.z};
    }

    public static BodyState fromStored(double[] v) throws DataCorruptionException {
        if (v.length != VALUES) {
            throw new DataCorruptionException("Estado de corpo com " + v.length + " valores; esperados " + VALUES);
        }
        try {
            return new BodyState(new Vector3d(v[0], v[1], v[2]), new Quaterniond(v[3], v[4], v[5], v[6]),
                    new Vector3d(v[7], v[8], v[9]), new Vector3d(v[10], v[11], v[12]));
        } catch (IllegalArgumentException e) {
            throw new DataCorruptionException("Estado de corpo invalido", e);
        }
    }
}
