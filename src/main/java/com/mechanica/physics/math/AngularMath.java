package com.mechanica.physics.math;

import org.joml.Matrix3d;
import org.joml.Matrix3dc;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Cinematica e dinamica angular sobre JOML (versao de precisao dupla).
 *
 * <p>Convencoes (ver docs/modulo-11-matematica.md): eixos do Minecraft (+X leste, +Y acima, +Z sul)
 * tratados como sistema destro; angulos em rad, velocidades em rad/s, torques em N·m, inercias em kg·m²;
 * um quaternion {@code q} rotaciona vetores do referencial LOCAL para o MUNDO; rotacao positiva segue a
 * regra da mao direita. Metodos com {@code dest}/argumento mutavel alteram e retornam esse objeto
 * (sem alocar quando possivel).
 */
public final class AngularMath {
    private AngularMath() {}

    /**
     * Integra a orientacao com velocidade angular {@code omegaWorld} (referencial do MUNDO) durante {@code dt}.
     * Usa o mapa exponencial do JOML ({@code Quaterniond.integrate}), que aproxima seno/cosseno por serie
     * para rotacoes minusculas por passo (erro observado ~5e-11 em 100 passos de 0,01 s a 1 rad/s), e renormaliza.
     */
    public static Quaterniond integrateOrientationWorld(Quaterniond q, Vector3dc omegaWorld, double dt) {
        MathUtil.requireFinite(omegaWorld, "omegaWorld");
        requireNonNegativeFinite(dt, "dt");
        q.integrate(dt, omegaWorld.x(), omegaWorld.y(), omegaWorld.z());
        return q.normalize();
    }

    /** Como {@link #integrateOrientationWorld} mas com {@code omegaBody} no referencial do CORPO. */
    public static Quaterniond integrateOrientationBody(Quaterniond q, Vector3dc omegaBody, double dt) {
        MathUtil.requireFinite(omegaBody, "omegaBody");
        Vector3d world = q.transform(omegaBody, new Vector3d());
        return integrateOrientationWorld(q, world, dt);
    }

    /**
     * Velocidade angular media (mundo) que leva a orientacao {@code q0} a {@code q1} em {@code dt}, pelo
     * caminho mais curto. Valida para rotacoes por passo menores que pi.
     */
    public static Vector3d angularVelocityBetween(Quaterniondc q0, Quaterniondc q1, double dt, Vector3d dest) {
        if (!(dt > 0.0) || !Double.isFinite(dt)) {
            throw new IllegalArgumentException("dt deve ser > 0: " + dt);
        }
        Quaterniond dq = new Quaterniond(q1).mul(new Quaterniond(q0).conjugate());
        if (dq.w < 0.0) {
            dq.set(-dq.x, -dq.y, -dq.z, -dq.w);
        }
        double s = Math.sqrt(dq.x * dq.x + dq.y * dq.y + dq.z * dq.z);
        if (s < 1.0e-15) {
            return dest.zero();
        }
        double angle = 2.0 * Math.atan2(s, dq.w);
        return dest.set(dq.x / s, dq.y / s, dq.z / s).mul(angle / dt);
    }

    /** Velocidade de um ponto de um corpo rigido: v = v_cm + omega x r (r relativo ao centro de massa). */
    public static Vector3d pointVelocity(Vector3dc linearVelocity, Vector3dc omega, Vector3dc r, Vector3d dest) {
        return omega.cross(r, dest).add(linearVelocity);
    }

    /** Tensor de inercia diagonal (eixos principais). Exige valores positivos e a desigualdade triangular fisica. */
    public static Matrix3d diagonalInertia(double ixx, double iyy, double izz) {
        if (!(ixx > 0.0 && iyy > 0.0 && izz > 0.0) || !Double.isFinite(ixx + iyy + izz)) {
            throw new IllegalArgumentException("Momentos de inercia devem ser positivos e finitos");
        }
        double tol = 1.0e-12 * Math.max(ixx, Math.max(iyy, izz));
        if (ixx > iyy + izz + tol || iyy > ixx + izz + tol || izz > ixx + iyy + tol) {
            throw new IllegalArgumentException("Inercia fisicamente impossivel (desigualdade triangular violada)");
        }
        return new Matrix3d().scaling(ixx, iyy, izz);
    }

    /** Esfera macica: I = 2/5 m r². */
    public static Matrix3d solidSphereInertia(double massKg, double radiusM) {
        double i = 0.4 * massKg * radiusM * radiusM;
        return diagonalInertia(i, i, i);
    }

    /** Tensor de inercia no MUNDO: R I R^T. */
    public static Matrix3d inertiaToWorld(Matrix3dc inertiaBody, Quaterniondc orientation, Matrix3d dest) {
        Matrix3d r = new Matrix3d().set(orientation);
        Matrix3d rt = r.transpose(new Matrix3d());
        return dest.set(r).mul(inertiaBody).mul(rt);
    }

    /**
     * Aceleracao angular no referencial do corpo pelas equacoes de Euler:
     * alpha = I^-1 (tau - omega x (I omega)).
     */
    public static Vector3d eulerAngularAcceleration(Matrix3dc inertiaBody, Vector3dc omegaBody, Vector3dc torqueBody, Vector3d dest) {
        Vector3d iw = inertiaBody.transform(omegaBody, new Vector3d());
        Vector3d gyroscopic = omegaBody.cross(iw, new Vector3d());
        Vector3d rhs = new Vector3d(torqueBody).sub(gyroscopic);
        if (!(inertiaBody.determinant() > 0.0)) {
            throw new IllegalArgumentException("Tensor de inercia singular ou invalido");
        }
        return inertiaBody.invert(new Matrix3d()).transform(rhs, dest);
    }

    /** Energia cinetica de rotacao: 1/2 omega . (I omega), em J. */
    public static double rotationalKineticEnergy(Matrix3dc inertiaBody, Vector3dc omegaBody) {
        return 0.5 * omegaBody.dot(inertiaBody.transform(omegaBody, new Vector3d()));
    }

    private static void requireNonNegativeFinite(double v, String name) {
        if (!(v >= 0.0) || !Double.isFinite(v)) {
            throw new IllegalArgumentException(name + " invalido: " + v);
        }
    }
}
