package com.mechanica.physics.aero;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import java.util.List;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Estabilidade estatica: se uma rajada inclinar o veiculo, o ar tende a corrigir ou a piorar? Calculada desviando um
 * pouco o corpo e medindo o momento. Serve para um painel dizer ao jogador que a cauda esta pequena ou o peso esta atras.
 *
 * @param pitchStiffness momento restaurador por radiano de arfagem (N·m/rad); positivo = estavel
 * @param yawStiffness idem para guinada
 * @param marginMeters quanto o centro de pressao fica atras do centro de massa; positivo = estavel
 */
public record StabilityAnalysis(double pitchStiffness, double yawStiffness, double marginMeters) {
    private static final double DEVIATION = Math.toRadians(1);

    public boolean pitchStable() {
        return pitchStiffness > 0.0;
    }

    public boolean yawStable() {
        return yawStiffness > 0.0;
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
        return new StabilityAnalysis(pitch[0], yaw[0], margin);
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
        drag.apply(probe, air);
        surfaces.forEach(s -> s.apply(probe, air));
        return new double[] {probe.torque().dot(q.transform(axis, new Vector3d())), probe.force().dot(q.transform(normal, new Vector3d()))};
    }
}
