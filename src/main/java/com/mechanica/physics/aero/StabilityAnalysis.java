package com.mechanica.physics.aero;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import java.util.List;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Estabilidade estatica (o arrasto do corpo pode ser nulo): se uma rajada inclinar o veiculo, o ar tende a corrigir ou a piorar? Calculada desviando um
 * pouco o corpo e medindo o momento. Serve para um painel dizer ao jogador que a cauda esta pequena ou o peso esta atras.
 *
 * @param pitchStiffness momento restaurador por radiano de arfagem (N·m/rad); positivo = estavel
 * @param yawStiffness idem para guinada
 * @param marginMeters quanto o centro de pressao fica atras do centro de massa; positivo = estavel
 * @param rollStiffness efeito diedro: momento que, com o vento entrando de lado, abaixa a asa do lado contrario ao vento
 *     (N·m/rad); positivo = o aviao se endireita sozinho numa curva derrapada
 */
public record StabilityAnalysis(double pitchStiffness, double yawStiffness, double marginMeters, double rollStiffness) {
    private static final double DEVIATION = Math.toRadians(1);
    /** Efeito diedro, por peso e envergadura, a partir do qual a rolagem conta como estavel (por radiano de derrapagem). */
    private static final double ROLL_STABLE = 0.05;

    public boolean pitchStable() {
        return pitchStiffness > 0.0;
    }

    public boolean yawStable() {
        return yawStiffness > 0.0;
    }

    /** Endireita as asas sozinho: diedro, asa alta ou deriva alta. Asa reta e baixa da perto de zero, o que e neutro. */
    public boolean rollStable(double weightNewtons, double spanMeters) {
        return rollStiffness > ROLL_STABLE * weightNewtons * spanMeters;
    }

    /**
     * @param forward frente do veiculo na grade local
     * @param up cima do veiculo na grade local, perpendicular a frente
     * @param speed velocidade de voo (m/s, > 0), para a frente
     */
    public static StabilityAnalysis of(RigidBody body, BodyDrag drag, List<LiftingSurface> surfaces, Vector3dc forward, Vector3dc up,
                                       double speed, double airDensity) {
        if (!(speed > 0.0) || !Double.isFinite(speed)) {
            throw new IllegalArgumentException("speed deve ser > 0: " + speed);
        }
        AirState air = new AirState(airDensity, new Vector3d());
        Vector3d right = forward.cross(up, new Vector3d());
        double[] pitch = derivative(body, drag, surfaces, forward, right, up, speed, air);
        double[] yaw = derivative(body, drag, surfaces, forward, up, right, speed, air);
        // forca normal por radiano aplicada a "margem" metros atras do centro de massa produz a rigidez
        double margin = Math.abs(pitch[1]) > 1.0e-9 ? pitch[0] / Math.abs(pitch[1]) : 0.0;
        return new StabilityAnalysis(pitch[0], yaw[0], margin, dihedralEffect(body, drag, surfaces, forward, up, speed, air));
    }

    /** Derrapa o corpo (nariz para a esquerda, vento entrando pela direita) e mede a rolagem que aparece. */
    private static double dihedralEffect(RigidBody body, BodyDrag drag, List<LiftingSurface> surfaces, Vector3dc forward, Vector3dc up, double speed, AirState air) {
        double[] r = new double[2];
        for (int k = 0; k < 2; k++) {
            double angle = k == 0 ? DEVIATION : -DEVIATION;
            Quaterniond q = new Quaterniond().fromAxisAngleRad(up.x(), up.y(), up.z(), angle);
            RigidBody probe = new RigidBody(body.mass(), new BodyState(new Vector3d(), q, new Vector3d(forward).mul(speed), new Vector3d()));
            if (drag != null) {
                drag.apply(probe, air);
            }
            surfaces.forEach(s -> s.apply(probe, air));
            r[k] = probe.torque().dot(q.transform(forward, new Vector3d()));
        }
        // nariz para a esquerda: a asa direita encontra o vento de frente; com diedro ela sobe e o aviao rola para a esquerda
        return -(r[0] - r[1]) / (2.0 * DEVIATION);
    }

    /** Rigidez em torno de {@code axis} e variacao da forca ao longo de {@code normal}, por radiano. */
    private static double[] derivative(RigidBody body, BodyDrag drag, List<LiftingSurface> surfaces, Vector3dc forward, Vector3dc axis,
                                       Vector3dc normal, double speed, AirState air) {
        double[] a = loads(body, drag, surfaces, forward, axis, normal, speed, air, DEVIATION);
        double[] b = loads(body, drag, surfaces, forward, axis, normal, speed, air, -DEVIATION);
        return new double[] {-(a[0] - b[0]) / (2.0 * DEVIATION), (a[1] - b[1]) / (2.0 * DEVIATION)};
    }

    private static double[] loads(RigidBody body, BodyDrag drag, List<LiftingSurface> surfaces, Vector3dc forward, Vector3dc axis,
                                  Vector3dc normal, double speed, AirState air, double angle) {
        // corpo girado de um angulo em relacao a direcao do voo, que continua sendo a frente original
        Quaterniond q = new Quaterniond().fromAxisAngleRad(axis.x(), axis.y(), axis.z(), angle);
        RigidBody probe = new RigidBody(body.mass(), new BodyState(new Vector3d(), q, new Vector3d(forward).mul(speed), new Vector3d()));
        if (drag != null) {
            drag.apply(probe, air);
        }
        surfaces.forEach(s -> s.apply(probe, air));
        return new double[] {probe.torque().dot(q.transform(axis, new Vector3d())), probe.force().dot(q.transform(normal, new Vector3d()))};
    }
}
