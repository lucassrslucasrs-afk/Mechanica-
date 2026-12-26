package com.mechanica.structures.vehicle;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Motor a jato: empurra para onde a entrada de ar aponta. Demora a ganhar forca, e perde um pouco dela com a velocidade e a altitude. */
public final class Jet {
    /** Tempo para seguir o acelerador (s). */
    private static final double SPOOL_SECONDS = 1.2;
    /** Empuxo que some por m/s, e o que sempre resta. */
    private static final double LOSS_PER_SPEED = 0.0035;
    private static final double LEAST = 0.35;
    private static final double DENSITY_POWER = 0.7;
    /** Giro do rotor no maximo e ligado sem forca (rad/s), so para desenhar. */
    private static final double MAX_OMEGA = 60.0;
    private static final double IDLE = 0.25;

    private final Vector3d position;
    private final Vector3d axis;
    private final EngineSize size;
    private double level;
    private boolean on;

    Jet(Vector3dc position, Vector3dc axis, EngineSize size) {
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

    double maxWatts() {
        return size.watts();
    }

    /** Potencia em uso (W). */
    double watts() {
        return Math.abs(level) * size.watts();
    }

    /** Giro do rotor (rad/s). */
    public double omega() {
        return on ? MAX_OMEGA * (IDLE + (1.0 - IDLE) * Math.abs(level)) : 0.0;
    }

    /** @param demand de -1 a 1; negativo com o reversor aberto @param running ligado e com carvao */
    void step(RigidBody body, double demand, boolean running, AirState air, double seconds) {
        on = running;
        level = demand >= 0.0 ? Math.max(0.0, level) : level; // o reversor fecha na hora: parado, ele empurraria o veiculo para tras
        level += ((running ? demand : 0.0) - level) * Math.min(1.0, seconds / SPOOL_SECONDS);
        Vector3d push = body.orientation().transform(axis, new Vector3d());
        double speed = Math.max(0.0, new Vector3d(body.velocity()).sub(air.wind()).dot(push));
        double thin = Math.pow(air.density() / AirState.SEA_LEVEL_DENSITY, DENSITY_POWER);
        body.applyForce(push.mul(size.thrust() * level * thin * Math.max(LEAST, 1.0 - LOSS_PER_SPEED * speed)), body.toWorld(position, new Vector3d()));
    }
}
