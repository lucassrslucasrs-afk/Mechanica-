package com.mechanica.structures.vehicle;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.buoyancy.WaterSurface;
import com.mechanica.physics.collision.TerrainView;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Helice na agua: empurra o quanto a potencia permite, e nada fora dela. */
public final class Screw {
    /** Parte da potencia do eixo que vai para a agua. */
    private static final double EFFICIENCY = 0.7;
    /** De re as pas trabalham ao contrario. */
    private static final double REVERSE = 0.55;
    /** Potencia que ela gasta girando no ar. */
    private static final double IDLING = 0.05;
    /** Giro no maximo (rad/s) e quanto dele muda por segundo. */
    private static final double FULL_OMEGA = 40.0;
    private static final double RESPONSE = 3.0;
    private static final int ITERATIONS = 30;

    private final Vector3d position;
    private final Vector3d axis;
    private final double maxWatts;
    private final double disc;
    private double effort;
    private double wash;
    private double watts;
    private final double radius;
    private double wet;

    /** @param axis para onde ela empurra, na grade local */
    Screw(Vector3dc position, Vector3dc axis, double maxWatts, double diameter) {
        this.position = new Vector3d(position);
        this.axis = new Vector3d(axis);
        this.maxWatts = maxWatts;
        this.radius = diameter / 2.0;
        this.disc = Math.PI * diameter * diameter / 4.0;
    }

    public Vector3dc position() {
        return position;
    }

    /** Para onde empurra, na grade local. */
    public Vector3dc axis() {
        return axis;
    }

    public double maxWatts() {
        return maxWatts;
    }

    /** Giro (rad/s), positivo empurrando para a frente. */
    public double omega() {
        return FULL_OMEGA * Math.min(1.0, 3.0 / Math.max(1.0, 2.0 * radius)) * effort; // a grande gira devagar, como as de navio
    }

    double radius() {
        return radius;
    }

    double effort() {
        return Math.abs(effort);
    }

    /** Quanto a agua sai mais depressa atras dela (m/s): e o que faz o leme funcionar com o barco parado. */
    double wash() {
        return wash;
    }

    /** Verdadeiro se tocava a agua no ultimo passo. */
    boolean wet() {
        return wet > 0.0;
    }

    double watts() {
        return watts;
    }

    /** @param demand de -1 a 1; @param share parte da potencia que a fonte da */
    void step(RigidBody body, TerrainView terrain, double demand, double share, double density, double seconds) {
        effort += Math.clamp(demand - effort, -RESPONSE * seconds, RESPONSE * seconds);
        Vector3d at = body.toWorld(position, new Vector3d());
        wet = WaterSurface.share(terrain, at.x, at.y, at.z, radius);
        double given = maxWatts * share * Math.abs(effort) * Math.abs(effort);
        given *= Math.max(IDLING, wet); // meio fora, ela so morde a parte de baixo
        watts = given;
        wash = 0.0;
        if (wet == 0.0 || given == 0.0) {
            return;
        }
        Vector3d push = body.orientation().transform(axis, new Vector3d()).mul(Math.signum(effort));
        double speed = Math.max(0.0, body.velocityAt(at, new Vector3d()).dot(push));
        double thrust = thrust(EFFICIENCY * given, speed, density) * (effort < 0.0 ? REVERSE : 1.0);
        wash = Math.signum(effort) * 2.0 * induced(thrust, speed, density);
        body.applyForce(push.mul(thrust), at);
    }

    /** Empuxo (N) com que esta potencia (W) acelera a agua do disco, com o barco nesta velocidade. */
    private double thrust(double power, double speed, double density) {
        double low = 0.0;
        double high = Math.cbrt(2.0 * density * disc * power * power); // parado
        for (int i = 0; i < ITERATIONS; i++) {
            double t = 0.5 * (low + high);
            if (t * (speed + induced(t, speed, density)) > power) {
                high = t;
            } else {
                low = t;
            }
        }
        return low;
    }

    private double induced(double thrust, double speed, double density) {
        return Math.sqrt(0.25 * speed * speed + thrust / (2.0 * density * disc)) - 0.5 * speed;
    }
}
