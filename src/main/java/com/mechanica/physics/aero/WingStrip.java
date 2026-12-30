package com.mechanica.physics.aero;

/**
 * Faixa de uma asa ao longo da envergadura.
 *
 * @param chordMeters largura media, do bordo de ataque ao de fuga
 * @param spanMeters comprimento da faixa
 * @param sweepRad quanto o bordo de ataque recua da raiz para a ponta; negativo avanca
 */
public record WingStrip(LiftingSurface surface, double chordMeters, double spanMeters, double sweepRad) {
    public WingStrip(LiftingSurface surface, double chordMeters, double spanMeters) {
        this(surface, chordMeters, spanMeters, 0.0);
    }
}
