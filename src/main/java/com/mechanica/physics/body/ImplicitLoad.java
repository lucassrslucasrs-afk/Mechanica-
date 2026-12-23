package com.mechanica.physics.body;

import java.util.function.Consumer;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Aplica forcas que dependem da velocidade (asas, resistencia do ar) sem instabilidade.
 *
 * <p>Tratadas como constantes no tick, elas podem passar do ponto: uma asa grande num corpo leve inverte o giro com mais
 * forca do que ele tinha, e isso cresce a cada tick. Aqui a variacao da forca com a velocidade entra na conta (Euler
 * implicito linearizado), entao o ar nunca devolve mais do que freou. Com forcas suaves o resultado e o mesmo.
 *
 * <p>Considera as forcas ja acumuladas no corpo (peso, motores): chamar depois delas.
 */
public final class ImplicitLoad {
    private static final int N = 6;
    private static final double PROBE = 1.0e-3;

    private ImplicitLoad() {}

    /** @param load aplica as forcas a um corpo, lendo so a pose e as velocidades dele */
    public static void apply(RigidBody body, Consumer<RigidBody> load, double seconds) {
        double[] force = wrench(body, load, -1);
        // (M - dt J) dv = dt (F + outras); a forca usada e F + J dv
        Vector3dc f = body.force();
        Vector3dc t = body.torque();
        double[] other = {f.x(), f.y(), f.z(), t.x(), t.y(), t.z()};
        double[][] slope = new double[N][N];
        double[][] a = new double[N][N + 1];
        double[][] mass = new double[N][N];
        for (int j = 0; j < N; j++) {
            double[] shifted = wrench(body, load, j);
            for (int i = 0; i < N; i++) {
                slope[i][j] = (shifted[i] - force[i]) / PROBE;
            }
            Vector3d unit = unit(j % 3);
            if (j < 3) {
                mass[j][j] = body.massKg();
            } else {
                Vector3d column = body.orientation().transformInverse(unit, new Vector3d());
                body.mass().inertia().transform(column, column);
                body.orientation().transform(column);
                mass[3][j] = column.x;
                mass[4][j] = column.y;
                mass[5][j] = column.z;
            }
        }
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                a[i][j] = mass[i][j] - seconds * slope[i][j];
            }
            a[i][N] = seconds * (force[i] + other[i]);
        }
        double[] change = solve(a);
        if (change == null) { // so com forcas que empurram a favor do movimento: usa a forca direta
            change = new double[N];
        }
        double[] used = force.clone();
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N; j++) {
                used[i] += slope[i][j] * change[j];
            }
        }
        body.applyCentralForce(new Vector3d(used[0], used[1], used[2]));
        body.applyTorque(new Vector3d(used[3], used[4], used[5]));
    }

    private static Vector3d unit(int axis) {
        return new Vector3d(axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0);
    }

    /** Forca e torque com uma das seis velocidades um pouco maior; {@code changed} = -1 para nenhuma. */
    private static double[] wrench(RigidBody body, Consumer<RigidBody> load, int changed) {
        RigidBody probe = new RigidBody(body.mass(), body.state());
        if (changed >= 0 && changed < 3) {
            probe.setVelocity(new Vector3d(body.velocity()).fma(PROBE, unit(changed)));
        } else if (changed >= 3) {
            probe.setAngularVelocity(new Vector3d(body.angularVelocity()).fma(PROBE, unit(changed - 3)));
        }
        load.accept(probe);
        Vector3dc f = probe.force();
        Vector3dc t = probe.torque();
        return new double[] {f.x(), f.y(), f.z(), t.x(), t.y(), t.z()};
    }

    /** Eliminacao de Gauss com pivo; nulo se singular. */
    private static double[] solve(double[][] a) {
        for (int c = 0; c < N; c++) {
            int best = c;
            for (int r = c + 1; r < N; r++) {
                if (Math.abs(a[r][c]) > Math.abs(a[best][c])) {
                    best = r;
                }
            }
            double[] swap = a[c];
            a[c] = a[best];
            a[best] = swap;
            if (!(Math.abs(a[c][c]) > 1.0e-9)) {
                return null;
            }
            for (int r = c + 1; r < N; r++) {
                double f = a[r][c] / a[c][c];
                for (int k = c; k <= N; k++) {
                    a[r][k] -= f * a[c][k];
                }
            }
        }
        double[] x = new double[N];
        for (int r = N - 1; r >= 0; r--) {
            double sum = a[r][N];
            for (int k = r + 1; k < N; k++) {
                sum -= a[r][k] * x[k];
            }
            x[r] = sum / a[r][r];
        }
        return x;
    }
}
