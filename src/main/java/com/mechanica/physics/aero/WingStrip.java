package com.mechanica.physics.aero;

import com.mechanica.structures.selection.GridPos;
import java.util.List;

/**
 * Faixa de uma asa ao longo da envergadura.
 *
 * @param chordMeters largura media, do bordo de ataque ao de fuga
 * @param spanMeters comprimento da faixa
 * @param sweepRad quanto o bordo de ataque recua da raiz para a ponta; negativo avanca
 * @param cells os blocos da faixa, para saber quais quebram
 */
public record WingStrip(LiftingSurface surface, double chordMeters, double spanMeters, double sweepRad, List<GridPos> cells) {
    public WingStrip {
        cells = List.copyOf(cells);
    }

    public WingStrip(LiftingSurface surface, double chordMeters, double spanMeters, double sweepRad) {
        this(surface, chordMeters, spanMeters, sweepRad, List.of());
    }

    public WingStrip(LiftingSurface surface, double chordMeters, double spanMeters) {
        this(surface, chordMeters, spanMeters, 0.0);
    }
}
