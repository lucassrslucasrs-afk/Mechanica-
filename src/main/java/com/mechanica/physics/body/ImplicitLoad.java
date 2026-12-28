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

    /**
     * Como {@link #apply}, refazendo a conta ate ela fechar. Atrito que satura em direcoes cruzadas, como o das rodas de um veiculo
     * dobrado, faz a conta de um passo so passar do ponto e tremer sem parar.
     */
    public static void settle(RigidBody body, Consumer<RigidBody> load, double seconds) {
        Vector3dc f = body.force();
        Vector3dc t = body.torque();
        double[] other = {f.x(), f.y(), f.z(), t.x(), t.y(), t.z()};
        double[][] mass = new double[N][N];
        for (int j = 0; j < N; j++) {
            Vector3d column = unit(j % 3);
            if (j < 3) {
                mass[j][j] = body.massKg();
            } else {
                body.orientation().transformInverse(column, column);
                body.mass().inertia().transform(column, column);
                body.orientation().transform(column);
                mass[3][j] = column.x;
                mass[4][j] = column.y;
                mass[5][j] = column.z;
            }
        }
        double[] change = new double[N];
        double[] force = wrench(body, load, -1, change);
        double[] missing = missing(mass, change, force, other, seconds);
        for (int round = 0; round < ROUNDS && size(missing, mass) > CLOSED; round++) {
            double[][] a = new double[N][N + 1];
            for (int j = 0; j < N; j++) {
                double[] shifted = wrench(body, load, j, change);
                for (int i = 0; i < N; i++) {
                    a[i][j] = mass[i][j] - seconds * (shifted[i] - force[i]) / PROBE;
                }
            }
            for (int i = 0; i < N; i++) {
                a[i][N] = missing[i];
            }
            double[] step = solve(a);
            if (step == null) {
                break;
            }
            double before = size(missing, mass);
            boolean better = false;
            for (double share = 1.0; share > LEAST_SHARE && !better; share *= 0.5) { // passou do ponto: anda menos
                double[] next = change.clone();
                for (int i = 0; i < N; i++) {
                    next[i] += share * step[i];
                }
                double[] there = wrench(body, load, -1, next);
                double[] left = missing(mass, next, there, other, seconds);
                if (size(left, mass) < before) {
                    change = next;
                    force = there;
                    missing = left;
                    better = true;
                }
            }
            if (!better) {
                break;
            }
        }
        body.applyCentralForce(new Vector3d(force[0], force[1], force[2]));
        body.applyTorque(new Vector3d(force[3], force[4], force[5]));
    }

    // de {@link #settle}
    private static final int ROUNDS = 6;
    /** Erro que ja nao importa (m/s, e rad/s vezes metro). */
    private static final double CLOSED = 1.0e-4;
    private static final double LEAST_SHARE = 0.05;

    private static double[] missing(double[][] mass, double[] change, double[] force, double[] other, double seconds) {
        double[] out = new double[N];
        for (int i = 0; i < N; i++) {
            out[i] = seconds * (force[i] + other[i]);
            for (int j = 0; j < N; j++) {
                out[i] -= mass[i][j] * change[j];
            }
        }
        return out;
    }

    private static double size(double[] missing, double[][] mass) {
        double sum = 0.0;
        for (int i = 0; i < N; i++) {
            sum += missing[i] * missing[i] / (mass[i][i] * mass[i][i]);
        }
        return Math.sqrt(sum);
    }

    private static Vector3d unit(int axis) {
        return new Vector3d(axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0);
    }

    /** Forca e torque com uma das seis velocidades um pouco maior; {@code changed} = -1 para nenhuma. */
    private static double[] wrench(RigidBody body, Consumer<RigidBody> load, int changed) {
        return wrench(body, load, changed, new double[N]);
    }

    /** @param from quanto as velocidades ja mudaram */
    private static double[] wrench(RigidBody body, Consumer<RigidBody> load, int changed, double[] from) {
        RigidBody probe = new RigidBody(body.mass(), body.state());
        probe.setVelocity(new Vector3d(body.velocity()).add(from[0], from[1], from[2]));
        probe.setAngularVelocity(new Vector3d(body.angularVelocity()).add(from[3], from[4], from[5]));
        if (changed >= 0 && changed < 3) {
            probe.setVelocity(new Vector3d(probe.velocity()).fma(PROBE, unit(changed)));
        } else if (changed >= 3) {
            probe.setAngularVelocity(new Vector3d(probe.angularVelocity()).fma(PROBE, unit(changed - 3)));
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
