package com.mechanica.physics.aero;

import com.mechanica.api.network.Face;

/**
 * Bloco de asa.
 *
 * @param up lado para onde sustenta: para cima numa asa, para o lado numa deriva
 * @param forward lado do bordo de ataque
 * @param cambered perfil curvo em vez de placa plana
 */
public record WingBlock(Face up, Face forward, boolean cambered) {
    public WingBlock {
        if (up == null || forward == null || up.axis() == forward.axis()) {
            throw new IllegalArgumentException("Asa precisa de up e forward perpendiculares");
        }
    }
}
