package com.mechanica.physics.rotation;

import com.mechanica.api.network.Axis;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Estado de rotacao de um eixo: angulo (rad, sempre em [0, 2 pi)) e velocidade angular (rad/s, com sinal).
 * Imutavel. O angulo e mantido normalizado a cada passo para preservar precisao em simulacoes longas.
 */
public record ShaftState(double angleRad, double omega) {
    public static final ShaftState STOPPED_AT_ZERO = new ShaftState(0.0, 0.0);

    public ShaftState {
        if (!Double.isFinite(angleRad) || !Double.isFinite(omega)) {
            throw new IllegalArgumentException("Estado de eixo nao finito: " + angleRad + ", " + omega);
        }
        angleRad = Rotation.wrapAngle(angleRad);
    }

    public static ShaftState ofRpm(double angleRad, double rpm) {
        return new ShaftState(angleRad, Rotation.rpmToRadPerSecond(rpm));
    }

    public double rpm() {
        return Rotation.radPerSecondToRpm(omega);
    }

    public RotationSense sense() {
        return RotationSense.of(omega);
    }

    /** Inverte o sentido de rotacao mantendo o modulo da velocidade (inversao instantanea, ex.: engrenagem inversora). */
    public ShaftState reversed() {
        return new ShaftState(angleRad, -omega);
    }

    /** Avanca {@code dt} segundos com aceleracao angular constante {@code alpha} (rad/s²), de forma exata. */
    public ShaftState advance(double alpha, double dt) {
        if (!Double.isFinite(alpha)) {
            throw new IllegalArgumentException("alpha nao finito: " + alpha);
        }
        if (!(dt >= 0.0) || !Double.isFinite(dt)) {
            throw new IllegalArgumentException("dt invalido: " + dt);
        }
        double angle = angleRad + omega * dt + 0.5 * alpha * dt * dt;
        return new ShaftState(angle, omega + alpha * dt);
    }

    public ShaftState withOmega(double newOmega) {
        return new ShaftState(angleRad, newOmega);
    }

    /** Vetor velocidade angular (mundo) para um eixo do mundo, integravel com {@code AngularMath}. */
    public Vector3d omegaVector(Axis axis, Vector3d dest) {
        return switch (axis) {
            case X -> dest.set(omega, 0, 0);
            case Y -> dest.set(0, omega, 0);
            case Z -> dest.set(0, 0, omega);
        };
    }

    /** Orientacao do eixo (para renderizacao/animacao): rotacao de {@code angleRad} em torno de {@code axis}. */
    public Quaterniond orientation(Axis axis, Quaterniond dest) {
        return switch (axis) {
            case X -> dest.fromAxisAngleRad(1, 0, 0, angleRad);
            case Y -> dest.fromAxisAngleRad(0, 1, 0, angleRad);
            case Z -> dest.fromAxisAngleRad(0, 0, 1, angleRad);
        };
    }

    /** Energia cinetica de rotacao 1/2 J omega² (J). */
    public double kineticEnergy(double inertiaKgM2) {
        AngularKinematics.requirePositiveInertia(inertiaKgM2);
        return 0.5 * inertiaKgM2 * omega * omega;
    }
}
