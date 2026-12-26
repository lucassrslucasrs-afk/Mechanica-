package com.mechanica.structures.vehicle;

import java.util.List;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Reparte uma forca e um torque pedidos entre propulsores que so empurram para um lado e giroscopios que so giram. Minimos quadrados com
 * limites, uma peca de cada vez, comecando do que valia antes: em veiculo parado ja comeca certo.
 */
final class ThrusterMix {
    private static final int ROWS = 6;
    private static final int GYRO = 3;
    private static final int SWEEPS = 40;
    /** Preco de usar uma peca: sem ele, propulsores opostos brigariam. */
    private static final double RIDGE = 1.0e-4;

    private final double[][] columns;
    private final double[] most;
    private final double[] use;
    private final double[] left = new double[ROWS];

    /** @param gyros quantos giroscopios */
    ThrusterMix(List<Thruster> thrusters, int gyros) {
        int n = thrusters.size();
        columns = new double[n + (gyros > 0 ? GYRO : 0)][ROWS];
        most = new double[columns.length];
        use = new double[columns.length];
    }

    /**
     * @param forces maior forca de cada propulsor agora (N)
     * @param force pedida, na grade local (N)
     * @param torque pedido em volta do centro de massa (N m)
     * @param gyro torque de todos os giroscopios em cada eixo (N m)
     * @param scale forca que conta como "grande" (N), e o braco que faz o mesmo com o torque (m)
     * @return quanto usar de cada propulsor, de 0 a 1; vale ate a proxima chamada
     */
    double[] solve(List<Thruster> thrusters, double[] forces, Vector3dc center, Vector3dc force, Vector3dc torque, double gyro, double scale, double arm) {
        int n = thrusters.size();
        double turn = 1.0 / (scale * arm);
        set(left, force, torque, 1.0 / scale, turn);
        for (int i = 0; i < columns.length; i++) {
            if (i < n) {
                Vector3d f = new Vector3d(thrusters.get(i).axis()).mul(forces[i]);
                set(columns[i], f, new Vector3d(thrusters.get(i).position()).sub(center).cross(f), 1.0 / scale, turn);
                most[i] = 1.0;
            } else {
                Vector3d t = new Vector3d(i == n ? gyro : 0.0, i == n + 1 ? gyro : 0.0, i == n + 2 ? gyro : 0.0);
                set(columns[i], new Vector3d(), t, 1.0 / scale, turn);
                most[i] = 1.0;
                use[i] = 0.0;
            }
            for (int k = 0; k < ROWS; k++) {
                left[k] -= columns[i][k] * use[i];
            }
        }
        for (int sweep = 0; sweep < SWEEPS; sweep++) {
            for (int i = 0; i < columns.length; i++) {
                double[] c = columns[i];
                double along = 0.0;
                double size = RIDGE;
                for (int k = 0; k < ROWS; k++) {
                    along += c[k] * left[k];
                    size += c[k] * c[k];
                }
                double next = Math.clamp(use[i] + (along - RIDGE * use[i]) / size, i < n ? 0.0 : -most[i], most[i]);
                double change = next - use[i];
                use[i] = next;
                for (int k = 0; k < ROWS; k++) {
                    left[k] -= c[k] * change;
                }
            }
        }
        return use;
    }

    /** Torque dos giroscopios na ultima conta (N m). */
    Vector3d gyro(int thrusters, double gyro) {
        return columns.length == thrusters ? new Vector3d() : new Vector3d(use[thrusters], use[thrusters + 1], use[thrusters + 2]).mul(gyro);
    }

    /** O que ficou por fazer do torque, em relacao ao grande. */
    double leftTorque() {
        return Math.sqrt(left[3] * left[3] + left[4] * left[4] + left[5] * left[5]);
    }

    double leftForce() {
        return Math.sqrt(left[0] * left[0] + left[1] * left[1] + left[2] * left[2]);
    }

    private static void set(double[] out, Vector3dc force, Vector3dc torque, double a, double b) {
        out[0] = a * force.x();
        out[1] = a * force.y();
        out[2] = a * force.z();
        out[3] = b * torque.x();
        out[4] = b * torque.y();
        out[5] = b * torque.z();
    }
}
