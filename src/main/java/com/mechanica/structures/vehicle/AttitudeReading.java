package com.mechanica.structures.vehicle;

import com.mechanica.physics.aero.FlightAxes;
import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;

/**
 * Inclinacao e giro do veiculo.
 *
 * @param pitch nariz acima do horizonte (rad)
 * @param roll asa direita abaixada (rad)
 * @param rates giros em arfagem, rolagem e guinada (rad/s)
 * @param upright cosseno da inclinacao total
 */
record AttitudeReading(double pitch, double roll, Vector3d rates, double upright) {
    static AttitudeReading of(RigidBody body, FlightAxes axes) {
        Vector3d up = body.orientation().transformInverse(new Vector3d(0, 1, 0), new Vector3d());
        double cosine = Math.clamp(up.dot(axes.up()), -1.0, 1.0);
        return new AttitudeReading(Math.asin(Math.clamp(up.dot(axes.forward()), -1.0, 1.0)), Math.atan2(-up.dot(axes.right()), cosine),
                axes.rates(body), cosine);
    }
}
