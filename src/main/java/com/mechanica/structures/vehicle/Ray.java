package com.mechanica.structures.vehicle;

import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.function.Function;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Raio contra caixa alinhada aos eixos. */
public final class Ray {
    /** @param distance m do olho ate o bloco */
    public record Hit(int index, double distance) {}

    private Ray() {}

    /** O bloco mais proximo na mira, entre alguns de uma estrutura; nulo se nenhum. @param look direcao unitaria no mundo */
    public static Hit pick(List<GridPos> blocks, RigidBody body, Vector3dc eye, Vector3dc look, double reach) {
        return pick(blocks, p -> body, eye, look, reach);
    }

    /** @param bodies corpo que leva cada bloco */
    public static Hit pick(List<GridPos> blocks, Function<GridPos, RigidBody> bodies, Vector3dc eye, Vector3dc look, double reach) {
        RigidBody body = null;
        Vector3d from = new Vector3d();
        Vector3d dir = new Vector3d();
        Hit best = null;
        double nearest = reach;
        for (int i = 0; i < blocks.size(); i++) {
            GridPos p = blocks.get(i);
            RigidBody its = bodies.apply(p);
            if (its != body) {
                body = its;
                body.toLocal(eye, from);
                body.orientation().transformInverse(look, dir);
            }
            double d = enter(from, dir, p.x(), p.y(), p.z(), p.x() + 1.0, p.y() + 1.0, p.z() + 1.0);
            if (d <= nearest) {
                nearest = d;
                best = new Hit(i, d);
            }
        }
        return best;
    }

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
