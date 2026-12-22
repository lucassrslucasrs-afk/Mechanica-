package com.mechanica.physics.collision;

import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Forma de colisao de uma estrutura, na grade local. So guarda os blocos da superficie. Imutavel. */
public final class BodyShape {
    private final Map<GridPos, Collider[]> cells = new HashMap<>();
    private final List<Collider> all = new ArrayList<>();
    private final GridBox bounds;

    public BodyShape(Map<GridPos, CellShape> shapes) {
        if (shapes.isEmpty()) {
            throw new IllegalArgumentException("Forma sem blocos");
        }
        GridBox box = null;
        for (GridPos p : shapes.keySet()) {
            box = box == null ? new GridBox(p, p) : box.including(p);
            Collider[] c = Colliders.of(p, q -> shapes.getOrDefault(q, CellShape.EMPTY));
            if (c.length > 0) {
                cells.put(p, c);
                all.addAll(List.of(c));
            }
        }
        this.bounds = box;
    }

    public GridBox bounds() {
        return bounds;
    }

    /** Caixas expostas (diagnostico de custo). */
    public int colliderCount() {
        return all.size();
    }

    List<Collider> colliders() {
        return all;
    }

    Collider[] at(GridPos p) {
        return cells.getOrDefault(p, Colliders.NONE);
    }
}
