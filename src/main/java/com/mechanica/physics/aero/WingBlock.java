package com.mechanica.physics.aero;

import com.mechanica.api.network.Face;

/**
 * Bloco de asa.
 *
 * @param up lado para onde sustenta: para cima numa asa, para o lado numa deriva
 * @param forward lado do bordo de ataque
 * @param cambered perfil curvo em vez de placa plana
 * @param rollRad inclinacao em torno do bordo de ataque, pela regra da mao direita em {@code forward}: diedro, cauda em V
 */
public record WingBlock(Face up, Face forward, boolean cambered, double rollRad) {
    /** Mais que isto, a asa vira deriva: use {@code up} de lado. */
    public static final double MAX_ROLL = Math.toRadians(60);

    public WingBlock {
        if (up == null || forward == null || up.axis() == forward.axis()) {
            throw new IllegalArgumentException("Asa precisa de up e forward perpendiculares");
        }
        if (!(Math.abs(rollRad) <= MAX_ROLL)) {
            throw new IllegalArgumentException("Inclinacao invalida: " + rollRad);
        }
    }

    public WingBlock(Face up, Face forward, boolean cambered) {
        this(up, forward, cambered, 0.0);
    }

    /** As duas metades de uma asa com diedro: iguais, so que inclinadas para lados opostos. */
    boolean mirrors(WingBlock other) {
        return up == other.up && forward == other.forward && cambered == other.cambered && Math.abs(Math.abs(rollRad) - Math.abs(other.rollRad)) < 1.0e-9;
    }
}
