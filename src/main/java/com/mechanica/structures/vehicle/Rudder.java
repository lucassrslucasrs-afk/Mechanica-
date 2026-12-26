package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Leme de barco: uma pa em pe na agua. Virado, desvia a agua que passa por ele; reto, mantem o barco no rumo.
 *
 * @param side quanto segue o volante: 1 na popa, -1 na proa, 0 sem barra ate o painel
 */
public record Rudder(Vector3dc position, double side) {
    /** Pa inteira virada (rad). */
    static final double MAX_ANGLE = 0.6;
    /** Area da pa (m2) e forca por seno do angulo. */
    private static final double AREA = 1.0;
    private static final double GRIP = 3.0;
    /** A agua que sai da helice alcanca lemes ate esta distancia atras dela (m), e este tanto alem das pas. */
    private static final double WASH_LENGTH = 3.5;
    private static final double WASH_WIDTH = 0.7;

    public Rudder {
        position = new Vector3d(position);
    }

    /** So le a velocidade do corpo. @param angle volante (rad), positivo = direita */
    void apply(RigidBody body, FlightAxes axes, double angle, double wash, double density) {
        Vector3d at = body.toWorld(position, new Vector3d());
        Vector3d v = body.velocityAt(at, new Vector3d());
        body.orientation().transformInverse(v, v);
        v.fma(wash, axes.forward()); // a agua da helice passa por ele como se o barco andasse mais
        Vector3d right = axes.right();
        double turn = angle * side;
        Vector3d normal = new Vector3d(right).mul(Math.cos(turn)).fma(Math.sin(turn), axes.forward());
        double along = Math.hypot(v.dot(axes.forward()), v.dot(right));
        double force = -0.5 * density * AREA * GRIP * v.dot(normal) * along;
        body.applyForce(body.orientation().transform(normal.mul(force)), at);
    }

    /** Quanto da agua de uma helice passa por aqui (m/s). */
    double wash(Screw screw, FlightAxes axes) {
        Vector3d apart = new Vector3d(position).sub(screw.position());
        double behind = -apart.dot(axes.forward());
        double aside = Math.hypot(apart.dot(axes.right()), apart.dot(axes.up()));
        return behind > 0.0 && behind < WASH_LENGTH && aside < screw.radius() + WASH_WIDTH && screw.wash() > 0.0 ? screw.wash() : 0.0;
    }
}
