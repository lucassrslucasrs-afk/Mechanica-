package com.mechanica.physics.math;

import org.joml.Quaterniondc;
import org.joml.Vector3dc;

/** Utilidades numericas e validacao de estados fisicos. */
public final class MathUtil {
    /** Tolerancia padrao para comparacoes em duplo precisao. */
    public static final double EPSILON = 1.0e-12;

    private MathUtil() {}

    public static boolean approxEquals(double a, double b, double tolerance) {
        return Math.abs(a - b) <= tolerance;
    }

    public static double clamp(double v, double min, double max) {
        if (min > max) {
            throw new IllegalArgumentException("min > max");
        }
        return v < min ? min : Math.min(v, max);
    }

    public static boolean isFinite(Vector3dc v) {
        return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
    }

    public static boolean isFinite(Quaterniondc q) {
        return Double.isFinite(q.x()) && Double.isFinite(q.y()) && Double.isFinite(q.z()) && Double.isFinite(q.w());
    }

    public static Vector3dc requireFinite(Vector3dc v, String name) {
        if (!isFinite(v)) {
            throw new IllegalArgumentException(name + " nao finito: " + v);
        }
        return v;
    }
}
