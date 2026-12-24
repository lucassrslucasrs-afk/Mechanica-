package com.mechanica.progression.manual;

import com.mechanica.api.network.Axis;

/**
 * Um grupo de blocos da cena que vai ate o fim do curso e volta, sem parar.
 *
 * @param x ponto por onde passa o eixo do giro (blocos); sem uso em {@link Kind#SLIDE}
 * @param reach angulo (rad) ou caminho (blocos) ate o fim do curso
 * @param seconds duracao da ida e da volta
 */
public record GroupMotion(Kind kind, Axis axis, double x, double y, double z, double reach, double seconds) {
    public enum Kind { SWING, SLIDE }

    public GroupMotion {
        if (!(seconds > 0.0) || !Double.isFinite(reach)) {
            throw new IllegalArgumentException("Movimento invalido: " + reach + " em " + seconds + " s");
        }
    }

    /** Onde esta depois de tanto tempo; comeca e termina devagar. */
    public double at(double time) {
        return 0.5 * reach * (1.0 - Math.cos(2.0 * Math.PI * time / seconds));
    }
}
