package com.mechanica.physics.math;

import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;

/**
 * Integradores numericos de proposito geral (puros, sem dependencias). Escolha:
 * <ul>
 *   <li>{@link #semiImplicitEuler}: ordem 1, simpletico (energia limitada em osciladores); barato, para
 *       dinamica por forca/torque em cada tick;</li>
 *   <li>{@link #velocityVerlet}: ordem 2, simpletico, para aceleracao dependente so da posicao;</li>
 *   <li>{@link #rk4}: ordem 4, para EDOs gerais (ex.: equacoes de Euler do corpo rigido).</li>
 * </ul>
 */
public final class Integrators {
    private Integrators() {}

    /** Derivada de um sistema y' = f(t, y): escreve em {@code dydt}. */
    @FunctionalInterface
    public interface Derivative {
        void eval(double t, double[] y, double[] dydt);
    }

    /** Posicao e velocidade (escalares ou por componente). */
    public record PosVel(double x, double v) {}

    /** v' = v + a dt; x' = x + v' dt (usa a velocidade ja atualizada). */
    public static PosVel semiImplicitEuler(double x, double v, double a, double dt) {
        double v1 = v + a * dt;
        return new PosVel(x + v1 * dt, v1);
    }

    /** Velocity Verlet para a(x). */
    public static PosVel velocityVerlet(double x, double v, DoubleUnaryOperator accelerationOfX, double dt) {
        double a0 = accelerationOfX.applyAsDouble(x);
        double x1 = x + v * dt + 0.5 * a0 * dt * dt;
        double a1 = accelerationOfX.applyAsDouble(x1);
        return new PosVel(x1, v + 0.5 * (a0 + a1) * dt);
    }

    /** Um passo RK4 de y' = f(t, y) escalar. */
    public static double rk4(DoubleBinaryOperator f, double t, double y, double dt) {
        double k1 = f.applyAsDouble(t, y);
        double k2 = f.applyAsDouble(t + dt / 2, y + dt / 2 * k1);
        double k3 = f.applyAsDouble(t + dt / 2, y + dt / 2 * k2);
        double k4 = f.applyAsDouble(t + dt, y + dt * k3);
        return y + dt / 6 * (k1 + 2 * k2 + 2 * k3 + k4);
    }

    /** Um passo RK4 de um sistema vetorial; {@code y} e atualizado no lugar. */
    public static void rk4(Derivative f, double t, double[] y, double dt) {
        int n = y.length;
        double[] k1 = new double[n];
        double[] k2 = new double[n];
        double[] k3 = new double[n];
        double[] k4 = new double[n];
        double[] tmp = new double[n];
        f.eval(t, y, k1);
        for (int i = 0; i < n; i++) tmp[i] = y[i] + dt / 2 * k1[i];
        f.eval(t + dt / 2, tmp, k2);
        for (int i = 0; i < n; i++) tmp[i] = y[i] + dt / 2 * k2[i];
        f.eval(t + dt / 2, tmp, k3);
        for (int i = 0; i < n; i++) tmp[i] = y[i] + dt * k3[i];
        f.eval(t + dt, tmp, k4);
        for (int i = 0; i < n; i++) y[i] += dt / 6 * (k1[i] + 2 * k2[i] + 2 * k3[i] + k4[i]);
    }
}
