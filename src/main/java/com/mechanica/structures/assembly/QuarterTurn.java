package com.mechanica.structures.assembly;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridPos;

/** Giro em torno do eixo vertical, em multiplos de 90 graus: os unicos que se encaixam na grade. Visto de cima. */
public enum QuarterTurn {
    NONE,
    /** Norte vira leste. */
    CLOCKWISE,
    HALF,
    COUNTERCLOCKWISE;

    public GridPos rotate(GridPos p) {
        return switch (this) {
            case NONE -> p;
            case CLOCKWISE -> new GridPos(-p.z(), p.y(), p.x());
            case HALF -> new GridPos(-p.x(), p.y(), -p.z());
            case COUNTERCLOCKWISE -> new GridPos(p.z(), p.y(), -p.x());
        };
    }

    public Face rotate(Face face) {
        if (face == null || this == NONE || face == Face.UP || face == Face.DOWN) {
            return face;
        }
        if (this == HALF) {
            return face.opposite();
        }
        Face right = switch (face) {
            case NORTH -> Face.EAST;
            case EAST -> Face.SOUTH;
            case SOUTH -> Face.WEST;
            default -> Face.NORTH;
        };
        return this == CLOCKWISE ? right : right.opposite();
    }

    /** Gira os lados de apoio e da outra metade. */
    BlockTraits rotate(BlockTraits t) {
        return t.withSupport(rotate(t.support())).withPartner(rotate(t.partner()));
    }
}
