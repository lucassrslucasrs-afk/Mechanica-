package com.mechanica.physics.collision;

/** Caixa dentro de uma celula, com coordenadas de 0 a 1 a partir do canto minimo. */
public record CellBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    public CellBox {
        if (!(minX < maxX && minY < maxY && minZ < maxZ)
                || !Double.isFinite(minX + minY + minZ + maxX + maxY + maxZ)) {
            throw new IllegalArgumentException("Caixa vazia ou invalida");
        }
    }
}
