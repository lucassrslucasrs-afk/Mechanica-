package com.mechanica.physics.collision;

import java.util.List;

/**
 * Forma de colisao de um bloco.
 *
 * @param full cubo inteiro: esconde as faces dos vizinhos
 * @param boxes caixas que o compoem; vazia = atravessavel
 */
public record CellShape(boolean full, List<CellBox> boxes, Surface surface) {
    public static final CellShape EMPTY = new CellShape(false, List.of(), Surface.DEFAULT);
    public static final CellShape FULL = solid(Surface.DEFAULT);

    public CellShape {
        boxes = List.copyOf(boxes);
        if (surface == null || (full && boxes.size() != 1)) {
            throw new IllegalArgumentException("Forma de bloco invalida");
        }
    }

    public static CellShape solid(Surface surface) {
        return new CellShape(true, List.of(new CellBox(0, 0, 0, 1, 1, 1)), surface);
    }

    public static CellShape partial(List<CellBox> boxes, Surface surface) {
        return new CellShape(false, boxes, surface);
    }
}
