package com.mechanica.physics.collision;

import java.util.List;

/**
 * Colisao entre duas caixas orientadas: eixos separadores (6 faces e 9 pares de arestas) e recorte da face incidente.
 * Tambem gera contatos a ate {@code margin} de distancia, para o solucionador agir antes da penetracao. Nao e thread-safe.
 */
final class BoxCollision {
    private static final double PARALLEL = 1.0e-6;
    /** Vantagem que uma aresta precisa ter sobre a melhor face (m): faces dao contatos mais estaveis. */
    private static final double EDGE_BIAS = 0.005;
    /** Seno da inclinacao tolerada para uma face coberta. */
    private static final double COVERED_TOLERANCE = 0.02;

    private final double[] polygon = new double[3 * 16];
    private final double[] clipped = new double[3 * 16];

    // melhor eixo encontrado
    private double best;
    private int kind; // 0 = face de A, 1 = face de B, 2 = arestas
    private int axisA;
    private int axisB;
    private double sign;
    private double nx;
    private double ny;
    private double nz;

    /** Acrescenta a {@code out} os contatos, com a normal de A para B. */
    void collide(OrientedBox a, OrientedBox b, double margin, List<Contact> out) {
        double dx = b.cx - a.cx;
        double dy = b.cy - a.cy;
        double dz = b.cz - a.cz;
        best = Double.NEGATIVE_INFINITY;
        if (!faces(a, b, dx, dy, dz, margin, 0, 1.0) || !faces(b, a, -dx, -dy, -dz, margin, 1, -1.0)
                || !edges(a, b, dx, dy, dz, margin) || best == Double.NEGATIVE_INFINITY) {
            return;
        }
        if (kind == 2) {
            edgeContact(a, b, out);
        } else if (kind == 0) {
            clip(a, b, axisA, sign, margin, out, 1.0);
        } else {
            clip(b, a, axisA, sign, margin, out, -1.0);
        }
    }

    /** Eixos das faces de {@code r}; falso se algum separa as caixas. {@code flip} leva a normal ao sentido A -> B. */
    private boolean faces(OrientedBox r, OrientedBox o, double dx, double dy, double dz, double margin, int which, double flip) {
        for (int i = 0; i < 3; i++) {
            double x = r.axes[3 * i];
            double y = r.axes[3 * i + 1];
            double z = r.axes[3 * i + 2];
            double d = dx * x + dy * y + dz * z;
            double reach = r.half[i] + o.extent(x, y, z);
            if (Math.abs(d) - reach > margin) {
                return false;
            }
            for (int s = -1; s <= 1; s += 2) {
                double separation = s * d - reach;
                if (separation > best && r.exposed(i, s) && reachable(o, -s * x, -s * y, -s * z)) {
                    best = separation;
                    kind = which;
                    axisA = i;
                    sign = s;
                    nx = flip * s * x;
                    ny = flip * s * y;
                    nz = flip * s * z;
                }
            }
        }
        return true;
    }

    private boolean edges(OrientedBox a, OrientedBox b, double dx, double dy, double dz, double margin) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double ax = a.axes[3 * i];
                double ay = a.axes[3 * i + 1];
                double az = a.axes[3 * i + 2];
                double bx = b.axes[3 * j];
                double by = b.axes[3 * j + 1];
                double bz = b.axes[3 * j + 2];
                double x = ay * bz - az * by;
                double y = az * bx - ax * bz;
                double z = ax * by - ay * bx;
                double length = Math.sqrt(x * x + y * y + z * z);
                if (length < PARALLEL) {
                    continue;
                }
                double d = dx * x + dy * y + dz * z;
                double scale = (d < 0.0 ? -1.0 : 1.0) / length;
                x *= scale;
                y *= scale;
                z *= scale;
                double separation = Math.abs(d) / length - a.extent(x, y, z) - b.extent(x, y, z);
                if (separation > margin) {
                    return false;
                }
                if (separation > best + EDGE_BIAS && reachable(a, x, y, z) && reachable(b, -x, -y, -z)) {
                    best = separation;
                    kind = 2;
                    axisA = i;
                    axisB = j;
                    nx = x;
                    ny = y;
                    nz = z;
                }
            }
        }
        return true;
    }

    /**
     * A caixa pode ser tocada vindo desta direcao (para fora dela)? Se a direcao se inclina para uma face coberta, o que
     * ha ali e a continuacao do bloco vizinho, e nao uma quina: numa emenda de piso so vale a normal do piso.
     */
    private static boolean reachable(OrientedBox box, double x, double y, double z) {
        if (box.faces == OrientedBox.ALL_FACES) {
            return true;
        }
        for (int k = 0; k < 3; k++) {
            double d = box.dot(k, x, y, z);
            if (Math.abs(d) > COVERED_TOLERANCE && !box.exposed(k, d)) {
                return false;
            }
        }
        return true;
    }

    /** Pontos mais proximos entre as duas arestas. */
    private void edgeContact(OrientedBox a, OrientedBox b, List<Contact> out) {
        double[] pa = {a.cx, a.cy, a.cz};
        double[] pb = {b.cx, b.cy, b.cz};
        for (int k = 0; k < 3; k++) {
            if (k != axisA) {
                double s = a.dot(k, nx, ny, nz) > 0.0 ? a.half[k] : -a.half[k];
                for (int c = 0; c < 3; c++) {
                    pa[c] += s * a.axes[3 * k + c];
                }
            }
            if (k != axisB) {
                double s = b.dot(k, nx, ny, nz) > 0.0 ? -b.half[k] : b.half[k];
                for (int c = 0; c < 3; c++) {
                    pb[c] += s * b.axes[3 * k + c];
                }
            }
        }
        double rx = pb[0] - pa[0];
        double ry = pb[1] - pa[1];
        double rz = pb[2] - pa[2];
        double u = a.dot(axisA, rx, ry, rz);
        double v = b.dot(axisB, rx, ry, rz);
        double c = a.dot(axisA, b.axes[3 * axisB], b.axes[3 * axisB + 1], b.axes[3 * axisB + 2]);
        double det = 1.0 - c * c;
        double s = (u - c * v) / det;
        double t = (c * u - v) / det;
        Contact k = new Contact();
        k.point.set(0.5 * (pa[0] + s * a.axes[3 * axisA] + pb[0] + t * b.axes[3 * axisB]),
                0.5 * (pa[1] + s * a.axes[3 * axisA + 1] + pb[1] + t * b.axes[3 * axisB + 1]),
                0.5 * (pa[2] + s * a.axes[3 * axisA + 2] + pb[2] + t * b.axes[3 * axisB + 2]));
        add(k, best, a, b, out);
    }

    /** Recorta a face de {@code o} mais voltada para a face de referencia de {@code r}. */
    private void clip(OrientedBox r, OrientedBox o, int axis, double s, double margin, List<Contact> out, double flip) {
        double x = s * r.axes[3 * axis];
        double y = s * r.axes[3 * axis + 1];
        double z = s * r.axes[3 * axis + 2];
        int inc = 0;
        double facing = 0.0;
        for (int k = 0; k < 3; k++) {
            double d = o.dot(k, x, y, z);
            if (Math.abs(d) > Math.abs(facing)) {
                facing = d;
                inc = k;
            }
        }
        int u = (inc + 1) % 3;
        int v = (inc + 2) % 3;
        double side = facing > 0.0 ? -o.half[inc] : o.half[inc];
        int count = 4;
        for (int i = 0; i < 4; i++) {
            double su = (i == 0 || i == 3 ? 1.0 : -1.0) * o.half[u];
            double sv = (i < 2 ? 1.0 : -1.0) * o.half[v];
            for (int c = 0; c < 3; c++) {
                double center = c == 0 ? o.cx - r.cx : c == 1 ? o.cy - r.cy : o.cz - r.cz; // relativo ao centro de r
                polygon[3 * i + c] = center + side * o.axes[3 * inc + c] + su * o.axes[3 * u + c] + sv * o.axes[3 * v + c];
            }
        }
        for (int k = 1; k <= 2 && count > 0; k++) {
            int plane = (axis + k) % 3;
            count = cut(r, plane, 1.0, count);
            count = cut(r, plane, -1.0, count);
        }
        for (int i = 0; i < count; i++) {
            double px = polygon[3 * i];
            double py = polygon[3 * i + 1];
            double pz = polygon[3 * i + 2];
            double depth = px * x + py * y + pz * z - r.half[axis];
            if (depth <= margin) {
                Contact k = new Contact();
                k.point.set(r.cx + px - 0.5 * depth * x, r.cy + py - 0.5 * depth * y, r.cz + pz - 0.5 * depth * z);
                add(k, depth, r, o, out);
            }
        }
    }

    /** Sutherland-Hodgman contra um plano lateral da face de referencia. */
    private int cut(OrientedBox r, int axis, double s, int count) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double di = s * r.dot(axis, polygon[3 * i], polygon[3 * i + 1], polygon[3 * i + 2]) - r.half[axis];
            double dj = s * r.dot(axis, polygon[3 * j], polygon[3 * j + 1], polygon[3 * j + 2]) - r.half[axis];
            if (di <= 0.0) {
                System.arraycopy(polygon, 3 * i, clipped, 3 * n++, 3);
            }
            if (di * dj < 0.0) {
                double t = di / (di - dj);
                for (int c = 0; c < 3; c++) {
                    clipped[3 * n + c] = polygon[3 * i + c] + t * (polygon[3 * j + c] - polygon[3 * i + c]);
                }
                n++;
            }
        }
        System.arraycopy(clipped, 0, polygon, 0, 3 * n);
        return n;
    }

    private void add(Contact k, double separation, OrientedBox a, OrientedBox b, List<Contact> out) {
        k.normal.set(nx, ny, nz);
        k.separation = separation;
        k.surface = Surface.combine(a.surface, b.surface);
        out.add(k);
    }
}
