package com.mechanica.physics.aero;

/**
 * Faixa de uma asa ao longo da envergadura.
 *
 * @param chordMeters largura media, do bordo de ataque ao de fuga
 * @param spanMeters comprimento da faixa
 */
public record WingStrip(LiftingSurface surface, double chordMeters, double spanMeters) {}
