package com.mechanica.structures.vehicle;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;

/** Assento; {@code facing} e para onde quem senta olha, sempre na horizontal. */
public record Seat(GridPos pos, Face facing) {
    public Seat {
        if (pos == null || facing == null || facing == Face.UP || facing == Face.DOWN) {
            throw new IllegalArgumentException("Assento invalido: " + pos + ", " + facing);
        }
    }
}
