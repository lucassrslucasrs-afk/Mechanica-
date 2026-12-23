package com.mechanica.client.render;

import com.mechanica.mechanical.grid.Cog;
import java.util.List;

/**
 * Peca que se mexe num bloco.
 *
 * @param model nome do modelo em {@code models/block/part}
 * @param copies quantas vezes se repete ao longo do bloco
 * @param everySide desenhada nos quatro lados
 * @param teeth engrenagem que precisa encaixar nas vizinhas, ou nulo
 */
record MovingPart(String model, Drive drive, int copies, boolean everySide, Cog.Size teeth, List<Motion> motions) {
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
        return new MovingPart(model, drive, 1, false, null, List.of(motions));
    }

    MovingPart repeated(int times) {
        return new MovingPart(model, drive, times, everySide, teeth, motions);
    }

    MovingPart meshing(Cog.Size size) {
        return new MovingPart(model, drive, copies, everySide, size, motions);
    }

    /**
     * Angulo (rad) somado ao giro para o dente de uma cair no vao da outra. Vizinhas de lado tem posicoes de paridade diferente, e
     * as da diagonal, igual; com estes valores os dois casos encaixam.
     *
     * @param odd paridade da soma das coordenadas do bloco
     */
    double toothOffset(boolean odd) {
        if (teeth == null || odd == (teeth == Cog.Size.LARGE)) {
            return 0.0;
        }
        return Math.PI / teeth.teeth();
    }

    MovingPart onEverySide() {
        return new MovingPart(model, drive, copies, true, teeth, motions);
    }
}
