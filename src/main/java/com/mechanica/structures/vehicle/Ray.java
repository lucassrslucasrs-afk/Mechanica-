package com.mechanica.structures.vehicle;

import org.joml.Vector3dc;

/** Raio contra caixa alinhada aos eixos. */
final class Ray {
    private Ray() {}

    /** Distancia ate entrar na caixa; 0 se ja esta dentro; infinito se erra. {@code dir} unitario. */
    static double enter(Vector3dc from, Vector3dc dir, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double near = 0.0;
        double far = Double.POSITIVE_INFINITY;
        double[] o = {from.x(), from.y(), from.z()};
        double[] d = {dir.x(), dir.y(), dir.z()};
        double[] lo = {minX, minY, minZ};
        double[] hi = {maxX, maxY, maxZ};
        for (int i = 0; i < 3; i++) {
            if (d[i] == 0.0) {
                if (o[i] < lo[i] || o[i] > hi[i]) {
                    return Double.POSITIVE_INFINITY;
                }
                continue;
            }
            double a = (lo[i] - o[i]) / d[i];
            double b = (hi[i] - o[i]) / d[i];
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
        }
        return near <= far ? near : Double.POSITIVE_INFINITY;
    }
}
