package com.mechanica.client.render;

import java.util.List;

/**
 * Peca que se mexe num bloco.
 *
 * @param model nome do modelo em {@code models/block/part}
 * @param copies quantas vezes se repete ao longo do bloco
 * @param everySide desenhada nos quatro lados
 */
record MovingPart(String model, Drive drive, int copies, boolean everySide, List<Motion> motions) {
    /** O que move a peca. */
    enum Drive {
        /** O eixo: gira sempre que ele gira, no sentido dele. */
        SHAFT,
        /** O trabalho: parada se a maquina nao esta produzindo. */
        WORK,
        /** A ponta de saida, no sentido dela. */
        OUTPUT;

        /** Verdadeiro se o sentido segue os eixos do mundo, e nao a frente do bloco. */
        boolean worldwide() {
            return this != WORK;
        }
    }

    MovingPart {
        motions = List.copyOf(motions);
    }

    static MovingPart part(String model, Drive drive, Motion... motions) {
        return new MovingPart(model, drive, 1, false, List.of(motions));
    }

    MovingPart repeated(int times) {
        return new MovingPart(model, drive, times, everySide, motions);
    }

    MovingPart onEverySide() {
        return new MovingPart(model, drive, copies, true, motions);
    }
}
