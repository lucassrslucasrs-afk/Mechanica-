package com.mechanica.physics.collision;

import com.mechanica.structures.selection.GridPos;
import java.util.Arrays;
import java.util.function.Function;

/**
 * Terreno em volta de um corpo, guardado em fila: blocos vizinhos da estrutura consultam os mesmos lugares muitas vezes, e achar
 * pelo indice e muito mais rapido que procurar pela posicao.
 */
final class TerrainWindow {
    /** Acima disto a memoria gasta nao compensa; vai direto a busca. */
    private static final int MAX_CELLS = 1 << 18;

    private final Function<GridPos, Collider[]> lookup;
    private Collider[][] cells = new Collider[0][];
    private int x0;
    private int y0;
    private int z0;
    private int sx;
    private int sy;
    private int sz;

    TerrainWindow(Function<GridPos, Collider[]> lookup) {
        this.lookup = lookup;
    }

    /** Muda de lugar; os limites entram na janela. */
    void move(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        x0 = minX;
        y0 = minY;
        z0 = minZ;
        sx = maxX - minX + 1;
        sy = maxY - minY + 1;
        sz = maxZ - minZ + 1;
        long size = (long) sx * sy * sz;
        if (size > MAX_CELLS) {
            sx = 0; // nada cabe: tudo vai pela busca
        } else if (cells.length < size) {
            cells = new Collider[(int) size][];
        } else {
            Arrays.fill(cells, 0, (int) size, null);
        }
    }

    Collider[] at(int x, int y, int z) {
        int i = x - x0;
        int j = y - y0;
        int k = z - z0;
        if (i < 0 || i >= sx || j < 0 || j >= sy || k < 0 || k >= sz) {
            return lookup.apply(new GridPos(x, y, z));
        }
        int n = (i * sy + j) * sz + k;
        Collider[] c = cells[n];
        if (c == null) {
            c = lookup.apply(new GridPos(x, y, z));
            cells[n] = c;
        }
        return c;
    }
}
