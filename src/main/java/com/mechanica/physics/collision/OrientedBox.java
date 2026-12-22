package com.mechanica.physics.collision;

import org.joml.Quaterniondc;
import org.joml.Vector3d;

/**
 * Caixa orientada no mundo, reutilizavel. A mascara diz quais faces podem ser tocadas: as cobertas por um bloco vizinho
 * ficam de fora, e e isso que impede um corpo de "tropecar" na emenda entre dois blocos de um piso liso.
 */
final class OrientedBox {
    static final int ALL_FACES = 0b111111;

    double cx;
    double cy;
    double cz;
    /** Eixos unitarios: eixo i em (axes[3i], axes[3i+1], axes[3i+2]). */
    final double[] axes = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    final double[] half = new double[3];
    int faces;
    Surface surface;

    static int faceBit(int axis, boolean positive) {
        return 1 << (2 * axis + (positive ? 1 : 0));
    }

    boolean exposed(int axis, double sign) {
        return (faces & faceBit(axis, sign > 0.0)) != 0;
    }

    void setAxes(Quaterniondc q, Vector3d temp) {
        for (int i = 0; i < 3; i++) {
            q.transform(temp.set(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0));
            axes[3 * i] = temp.x;
            axes[3 * i + 1] = temp.y;
            axes[3 * i + 2] = temp.z;
        }
    }

    double dot(int axis, double x, double y, double z) {
        return axes[3 * axis] * x + axes[3 * axis + 1] * y + axes[3 * axis + 2] * z;
    }

    /** Meia largura da caixa projetada numa direcao unitaria. */
    double extent(double x, double y, double z) {
        return half[0] * Math.abs(dot(0, x, y, z)) + half[1] * Math.abs(dot(1, x, y, z)) + half[2] * Math.abs(dot(2, x, y, z));
    }
}
