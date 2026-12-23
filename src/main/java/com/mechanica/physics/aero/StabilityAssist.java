package com.mechanica.physics.aero;

import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;

/**
 * Assistencia de estabilidade: amortece giros e, sem comando do piloto, nivela o veiculo. Atua so nas superficies de
 * controle, entao depende de velocidade e de haver superficies: nao segura um aviao parado.
 *
 * @param damping comando por rad/s de giro (0 = desligado)
 * @param leveling comando por radiano de inclinacao, aplicado so nos eixos que o piloto soltou (0 = desligado)
 */
public record StabilityAssist(double damping, double leveling) {
    public static final StabilityAssist OFF = new StabilityAssist(0, 0);
    public static final StabilityAssist STANDARD = new StabilityAssist(0.8, 1.0);

    public StabilityAssist {
        if (!(damping >= 0.0) || !(leveling >= 0.0) || !Double.isFinite(damping + leveling)) {
            throw new IllegalArgumentException("Assistencia invalida");
        }
    }

    public PilotInput apply(PilotInput pilot, RigidBody body, FlightAxes axes) {
        Vector3d rates = axes.rates(body);
        Vector3d worldUp = body.orientation().transformInverse(new Vector3d(0, 1, 0), new Vector3d());
        // nariz acima do horizonte e asa direita abaixada, em radianos
        double noseUp = Math.asin(Math.clamp(worldUp.dot(axes.forward()), -1.0, 1.0));
        double rightDown = Math.atan2(-worldUp.dot(axes.right()), worldUp.dot(axes.up()));
        double pitch = pilot.pitch() - damping * rates.x - (pilot.pitch() == 0.0 ? leveling * noseUp : 0.0);
        double roll = pilot.roll() - damping * rates.y - (pilot.roll() == 0.0 ? leveling * rightDown : 0.0);
        return PilotInput.clamped(pitch, roll, pilot.yaw() - damping * rates.z);
    }
}
