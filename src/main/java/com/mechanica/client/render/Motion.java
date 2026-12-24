package com.mechanica.client.render;

import com.mechanica.api.network.Axis;

/**
 * Um movimento de uma peca, na pose do modelo (frente para o norte).
 *
 * @param axis eixo do giro ou direcao do deslocamento
 * @param x ponto por onde passa o eixo do giro, em dezesseis avos de bloco
 * @param ratio voltas da peca por volta da maquina
 * @param amplitude deslocamento (dezesseis avos de bloco) ou angulo (rad) no fim do curso
 */
record Motion(Kind kind, Axis axis, double x, double y, double z, double ratio, double amplitude) {
    enum Kind {
        /** Gira sem parar. */
        SPIN,
        /** Gira para um lado e para o outro. */
        SWING,
        /** Vai e volta. */
        SLIDE,
        /** Desce depressa, espera e volta devagar. */
        HAMMER,
        /** Anda sem fim: ao sair de um lado do bloco, entra do outro. */
        SCROLL
    }

    private static final double PIXELS = 16.0;
    private static final double STRIKE = 0.12;
    private static final double HOLD = 0.30;
    private static final double RETURN = 0.75;

    static Motion spin(Axis axis, double x, double y, double z, double ratio) {
        return new Motion(Kind.SPIN, axis, x, y, z, ratio, 0.0);
    }

    static Motion swing(Axis axis, double x, double y, double z, double ratio, double radians) {
        return new Motion(Kind.SWING, axis, x, y, z, ratio, radians);
    }

    static Motion slide(Axis axis, double ratio, double pixels) {
        return new Motion(Kind.SLIDE, axis, 0.0, 0.0, 0.0, ratio, pixels);
    }

    static Motion hammer(Axis axis, double ratio, double pixels) {
        return new Motion(Kind.HAMMER, axis, 0.0, 0.0, 0.0, ratio, pixels);
    }

    /** @param pixelsPerMeter sinal = sentido */
    static Motion scroll(Axis axis, double pixelsPerMeter) {
        return new Motion(Kind.SCROLL, axis, 0.0, 0.0, 0.0, pixelsPerMeter, 0.0);
    }

    boolean turns() {
        return kind == Kind.SPIN || kind == Kind.SWING;
    }

    /**
     * Angulo (rad) ou deslocamento (dezesseis avos de bloco).
     *
     * @param angle angulo ou caminho da maquina
     * @param offset posicao de partida, para pecas repetidas; so vale em {@link Kind#SCROLL}
     */
    double at(double angle, double offset) {
        double turned = angle * ratio;
        return switch (kind) {
            case SPIN -> turned % (2.0 * Math.PI);
            case SWING, SLIDE -> amplitude * Math.sin(turned);
            case HAMMER -> amplitude * strike(turned / (2.0 * Math.PI));
            case SCROLL -> floorMod(offset + turned, PIXELS);
        };
    }

    private static double strike(double turns) {
        double p = floorMod(turns, 1.0);
        if (p < STRIKE) {
            return p * p / (STRIKE * STRIKE);
        }
        if (p < HOLD) {
            return 1.0;
        }
        return p < RETURN ? (RETURN - p) / (RETURN - HOLD) : 0.0;
    }

    /** Verdadeiro se a martelada bateu entre um angulo e o seguinte. */
    static boolean struck(double before, double after, double ratio) {
        double cycle = ratio / (2.0 * Math.PI);
        return Math.floor(after * cycle - STRIKE) != Math.floor(before * cycle - STRIKE);
    }

    private static double floorMod(double value, double period) {
        return value - period * Math.floor(value / period);
    }
}
