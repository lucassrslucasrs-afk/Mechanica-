package com.mechanica.structures.vehicle;

import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Propulsor de plasma: empurra para um lado so, com eletricidade, com ou sem ar. Depressa, a mesma potencia da menos forca: a energia
 * que o veiculo ganha nunca passa da que ele gasta.
 */
public final class Thruster {
    /** Tempo para seguir o comando (s). */
    private static final double LAG = 0.15;
    private static final double FAINT = 0.005;

    private final Vector3d position;
    private final Vector3d axis;
    private final EngineSize size;
    private double level;

    Thruster(Vector3dc position, Vector3dc axis, EngineSize size) {
        this.position = new Vector3d(position);
        this.axis = new Vector3d(axis);
        this.size = size;
    }

    public Vector3dc position() {
        return position;
    }

    /** Para onde empurra, na grade local. */
    public Vector3dc axis() {
        return axis;
    }

    /** Forca em uso, de 0 a 1. */
    public double level() {
        return level;
    }

    double maxWatts() {
        return size.watts();
    }

    double maxForce() {
        return size.thrust();
    }

    double watts() {
        return level * size.watts();
    }

    /** Maior forca nesta velocidade (N). */
    double force(RigidBody body) {
        double speed = body.velocity().dot(body.orientation().transform(axis, new Vector3d()));
        double free = size.watts() / size.thrust(); // ate aqui a forca e toda
        return size.thrust() * Math.min(1.0, free / Math.max(free, speed));
    }

    /** @param demand de 0 a 1 */
    void step(RigidBody body, double demand, double seconds) {
        level += (Math.clamp(demand, 0.0, 1.0) - level) * Math.min(1.0, seconds / LAG);
        if (demand <= 0.0 && level < FAINT) {
            level = 0.0;
        }
        if (level > 0.0) {
            body.applyForce(body.orientation().transform(axis, new Vector3d()).mul(level * force(body)), body.toWorld(position, new Vector3d()));
        }
    }
}
