package com.mechanica.structures.selection;

import com.mechanica.api.network.Face;

/** Cola entre dois blocos vizinhos. Guardada sempre do mesmo lado, entao a ordem dos blocos nao importa. */
public record Bond(GridPos pos, Face face) {
    public Bond {
        if (pos == null || face == null) {
            throw new IllegalArgumentException("pos e face obrigatorios");
        }
        if (face == Face.DOWN || face == Face.NORTH || face == Face.WEST) {
            pos = pos.relative(face);
            face = face.opposite();
        }
    }
}
