package com.mechanica.physics.aero;

import com.mechanica.physics.body.RigidBody;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Assistencia de estabilidade: amortece giros e, sem comando do piloto, nivela o veiculo. Atua so nas superficies de
 * controle, entao depende de velocidade e de haver superficies: nao segura um aviao parado. Cada eixo tem a sua forca,
 * para que um aviao mal desenhado nao seja salvo por ela.
 *
 * @param damping comando por rad/s de giro em arfagem, rolagem e guinada (0 = desligado)
 * @param leveling comando por radiano de inclinacao, em arfagem e rolagem, aplicado so nos eixos que o piloto soltou
 */
public record StabilityAssist(Vector3dc damping, double pitchLeveling, double rollLeveling) {
    public static final StabilityAssist OFF = new StabilityAssist(0, 0);
    public static final StabilityAssist STANDARD = new StabilityAssist(0.8, 1.0);
    /** Sem estabilidade natural num eixo, sobra so isto de amortecimento nele. */
    private static final double WEAK = 0.15;
    /** Efeito diedro negativo tolerado, por peso e envergadura: uma deriva baixa ou asa reta nao contam como anedro. */
    private static final double ROLL_SLACK = 0.05;

    public StabilityAssist {
        damping = new Vector3d(damping);
        if (!(damping.x() >= 0.0 && damping.y() >= 0.0 && damping.z() >= 0.0) || !(pitchLeveling >= 0.0) || !(rollLeveling >= 0.0)
                || !Double.isFinite(damping.x() + damping.y() + damping.z() + pitchLeveling + rollLeveling)) {
            throw new IllegalArgumentException("Assistencia invalida");
        }
    }

    public StabilityAssist(double damping, double leveling) {
        this(new Vector3d(damping, damping, damping), leveling, leveling);
    }

    /**
     * A ajuda que o proprio desenho permite: o ar ja tende a corrigir num eixo, a ajuda so suaviza; nao tende, quase nao ha
     * ajuda e o aviao diverge, como um de verdade.
     */
    public static StabilityAssist of(StabilityAnalysis s, double weightNewtons, double spanMeters) {
        double pitch = s.pitchStable() ? 1.0 : WEAK;
        double yaw = s.yawStable() ? 1.0 : WEAK;
        // asa reta e neutra: a ajuda ainda nivela; so asa caida para fora (anedro) faz o aviao tombar sozinho
        double roll = s.rollStiffness() >= -ROLL_SLACK * weightNewtons * spanMeters ? 1.0 : WEAK;
        return new StabilityAssist(new Vector3d(STANDARD.damping.x() * pitch, STANDARD.damping.y() * Math.max(roll, 0.5), STANDARD.damping.z() * yaw),
                s.pitchStable() ? STANDARD.pitchLeveling : 0.0, STANDARD.rollLeveling * roll);
    }

    public PilotInput apply(PilotInput pilot, RigidBody body, FlightAxes axes) {
        Vector3d rates = axes.rates(body);
        Vector3d worldUp = body.orientation().transformInverse(new Vector3d(0, 1, 0), new Vector3d());
        // nariz acima do horizonte e asa direita abaixada, em radianos
        double noseUp = Math.asin(Math.clamp(worldUp.dot(axes.forward()), -1.0, 1.0));
        double rightDown = Math.atan2(-worldUp.dot(axes.right()), worldUp.dot(axes.up()));
        double pitch = pilot.pitch() - damping.x() * rates.x - (pilot.pitch() == 0.0 ? pitchLeveling * noseUp : 0.0);
        double roll = pilot.roll() - damping.y() * rates.y - (pilot.roll() == 0.0 ? rollLeveling * rightDown : 0.0);
        return PilotInput.clamped(pitch, roll, pilot.yaw() - damping.z() * rates.z);
    }
}
