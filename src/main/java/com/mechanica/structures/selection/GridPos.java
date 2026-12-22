package com.mechanica.structures.selection;

import com.mechanica.api.network.Face;

/** Posicao de um bloco. A ordem natural (y, z, x) deixa os resultados deterministicos. */
public record GridPos(int x, int y, int z) implements Comparable<GridPos> {
    public GridPos relative(Face face) {
        return switch (face) {
            case DOWN -> new GridPos(x, y - 1, z);
            case UP -> new GridPos(x, y + 1, z);
            case NORTH -> new GridPos(x, y, z - 1);
            case SOUTH -> new GridPos(x, y, z + 1);
            case WEST -> new GridPos(x - 1, y, z);
            case EAST -> new GridPos(x + 1, y, z);
        };
    }

    /** Coordenadas costumam ser vizinhas; o espalhamento evita colisoes em cadeia no mapa. */
    @Override
    public int hashCode() {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        return (int) (h ^ (h >>> 32));
    }

    @Override
    public int compareTo(GridPos o) {
        int c = Integer.compare(y, o.y);
        if (c == 0) {
            c = Integer.compare(z, o.z);
        }
        return c != 0 ? c : Integer.compare(x, o.x);
    }
}
