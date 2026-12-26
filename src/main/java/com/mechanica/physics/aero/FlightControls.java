package com.mechanica.physics.aero;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.physics.propulsion.AirState;
import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Liga os comandos do piloto as superficies moveis. O papel de cada uma sai da POSICAO dela: atras e horizontal vira
 * profundor, nas pontas vira aileron, vertical vira leme, e formatos mistos (asa em delta, cauda em V) recebem a mistura
 * certa sem configuracao.
 */
public final class FlightControls {
    /** Funcao dominante de uma superficie. */
    public enum Role {
        ELEVATOR,
        AILERON,
        RUDDER,
        /** Perto demais do centro de massa para controlar algo. */
        NONE
    }

    /** Alavanca, em relacao a melhor superficie do eixo, abaixo da qual o comando nao e usado. */
    private static final double MIN_AUTHORITY = 0.15;

    private final List<ControlSurface> surfaces;
    private final double[] deflection;
    /** Quanto os flapes baixam (rad), sobrando curso para os ailerons, e a velocidade deles (rad/s). */
    private static final double FLAP_ANGLE = 0.24;
    private static final double FLAP_RATE = 0.12;
    private double flaps;
    private double lowered;

    /** @param deflections estado salvo; nulo = todas neutras */
    public FlightControls(List<ControlSurface> surfaces, double[] deflections) {
        this.surfaces = List.copyOf(surfaces);
        this.deflection = new double[surfaces.size()];
        if (deflections != null) {
            if (deflections.length != deflection.length) {
                throw new IllegalArgumentException("Esperadas " + deflection.length + " deflexoes: " + deflections.length);
            }
            for (int i = 0; i < deflection.length; i++) {
                double limit = surfaces.get(i).maxDeflectionRad();
                if (!Double.isFinite(deflections[i])) {
                    throw new IllegalArgumentException("Deflexao nao finita");
                }
                deflection[i] = Math.clamp(deflections[i], -limit, limit);
            }
        }
    }

    /** Baixa as superficies da asa dos dois lados, para voar mais devagar. @param setting de 0 a 1 */
    public void setFlaps(double setting) {
        flaps = Math.clamp(setting, 0.0, 1.0);
    }

    /** Quanto os flapes estao baixados agora (rad). */
    public double lowered() {
        return lowered;
    }

    public List<ControlSurface> surfaces() {
        return surfaces;
    }

    /** Deflexoes atuais (rad), para salvar e desenhar. */
    public double[] deflections() {
        return deflection.clone();
    }

    /** Momento por unidade de forca em cada eixo (arfagem, rolagem, guinada), relativo a melhor superficie. */
    private double[][] authority(Vector3dc center, FlightAxes axes) {
        double[][] a = new double[surfaces.size()][3];
        double[] best = new double[3];
        for (int i = 0; i < a.length; i++) {
            LiftingSurface s = surfaces.get(i).strip().surface();
            Vector3d moment = new Vector3d(s.position()).sub(center).cross(s.up()); // so a alavanca: uma faixa estreita vira tanto quanto uma larga
            a[i][0] = moment.dot(axes.right());
            a[i][1] = moment.dot(axes.forward());
            a[i][2] = moment.dot(axes.down());
            for (int k = 0; k < 3; k++) {
                best[k] = Math.max(best[k], Math.abs(a[i][k]));
            }
        }
        for (double[] row : a) {
            for (int k = 0; k < 3; k++) {
                row[k] = best[k] > 0.0 ? row[k] / best[k] : 0.0;
                if (Math.abs(row[k]) < MIN_AUTHORITY) {
                    row[k] = 0.0;
                }
            }
        }
        return a;
    }

    public Role role(int surface, RigidBody body, FlightAxes axes) {
        double[] a = authority(body.mass().center(), axes)[surface];
        double pitch = Math.abs(a[0]);
        double roll = Math.abs(a[1]);
        double yaw = Math.abs(a[2]);
        if (pitch + roll + yaw == 0.0) {
            return Role.NONE;
        }
        return pitch >= roll && pitch >= yaw ? Role.ELEVATOR : roll >= yaw ? Role.AILERON : Role.RUDDER;
    }

    /** Move os atuadores em direcao ao comando, respeitando velocidade e torque de cada um. */
    public void update(PilotInput input, RigidBody body, FlightAxes axes, AirState air, double seconds) {
        if (!(seconds > 0.0) || !Double.isFinite(seconds)) {
            throw new IllegalArgumentException("seconds deve ser > 0: " + seconds);
        }
        double[][] a = authority(body.mass().center(), axes);
        lowered += Math.clamp(flaps * FLAP_ANGLE - lowered, -FLAP_RATE * seconds, FLAP_RATE * seconds);
        for (int i = 0; i < deflection.length; i++) {
            ControlSurface s = surfaces.get(i);
            double command = Math.clamp(a[i][0] * input.pitch() + a[i][1] * input.roll() + a[i][2] * input.yaw(), -1.0, 1.0);
            Vector3d point = body.toWorld(s.strip().surface().position(), new Vector3d());
            double speed = body.velocityAt(point, new Vector3d()).sub(air.wind()).length();
            double limit = s.reachable(0.5 * air.density() * speed * speed);
            double target = Math.clamp(command * s.maxDeflectionRad() + (onWing(a[i], s, axes) ? lowered : 0.0), -limit, limit);
            double step = s.rateRadPerS() * seconds;
            deflection[i] = Math.clamp(deflection[i] + Math.clamp(target - deflection[i], -step, step), -limit, limit);
        }
    }

    /** Deitada, e longe da cauda: serve de flape. */
    private static boolean onWing(double[] authority, ControlSurface s, FlightAxes axes) {
        return Math.abs(authority[0]) < 0.5 && s.strip().surface().up().dot(axes.up()) > 0.5;
    }

    /** Aplica as forcas das superficies moveis para o proximo passo. */
    public void apply(RigidBody body, AirState air) {
        for (int i = 0; i < deflection.length; i++) {
            surfaces.get(i).at(deflection[i]).apply(body, air);
        }
    }
}
