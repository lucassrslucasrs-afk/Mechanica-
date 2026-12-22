package com.mechanica.physics.collision;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.function.Function;

/** Monta as caixas de colisao de uma celula a partir dela e das vizinhas. */
final class Colliders {
    static final Collider[] NONE = {};

    private Colliders() {}

    static Collider[] of(GridPos p, Function<GridPos, CellShape> shapes) {
        CellShape shape = shapes.apply(p);
        if (shape.boxes().isEmpty()) {
            return NONE;
        }
        int covered = 0;
        for (Face face : Face.values()) {
            if (shapes.apply(p.relative(face)).full()) {
                covered |= bit(face);
            }
        }
        if (shape.full() && covered == OrientedBox.ALL_FACES) {
            return NONE; // interior: nada o alcanca
        }
        Collider[] out = new Collider[shape.boxes().size()];
        for (int i = 0; i < out.length; i++) {
            CellBox b = shape.boxes().get(i);
            // so a face encostada no limite da celula e escondida pelo vizinho
            int hidden = (b.minX() <= 0 ? bit(Face.WEST) : 0) | (b.maxX() >= 1 ? bit(Face.EAST) : 0)
                    | (b.minY() <= 0 ? bit(Face.DOWN) : 0) | (b.maxY() >= 1 ? bit(Face.UP) : 0)
                    | (b.minZ() <= 0 ? bit(Face.NORTH) : 0) | (b.maxZ() >= 1 ? bit(Face.SOUTH) : 0);
            out[i] = new Collider(p.x() + 0.5 * (b.minX() + b.maxX()), p.y() + 0.5 * (b.minY() + b.maxY()),
                    p.z() + 0.5 * (b.minZ() + b.maxZ()), 0.5 * (b.maxX() - b.minX()), 0.5 * (b.maxY() - b.minY()),
                    0.5 * (b.maxZ() - b.minZ()), OrientedBox.ALL_FACES & ~(covered & hidden), shape.surface());
        }
        return out;
    }

    private static int bit(Face face) {
        return switch (face) {
            case WEST -> OrientedBox.faceBit(0, false);
            case EAST -> OrientedBox.faceBit(0, true);
            case DOWN -> OrientedBox.faceBit(1, false);
            case UP -> OrientedBox.faceBit(1, true);
            case NORTH -> OrientedBox.faceBit(2, false);
            case SOUTH -> OrientedBox.faceBit(2, true);
        };
    }
}
