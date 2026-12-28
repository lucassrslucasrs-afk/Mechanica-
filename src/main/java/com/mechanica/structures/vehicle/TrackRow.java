package com.mechanica.structures.vehicle;

import java.util.List;

/**
 * Um lado de esteira.
 *
 * @param wheels rodas dela, de tras para a frente, pelo indice em {@link VehicleParts#wheels}
 * @param tense tem um tensor
 * @param carried a parte de cima tem apoio que baste
 * @param linked uma barra de direcao chega ate ela ou ao diferencial para esteiras que a move
 * @param across lugar dela de lado (m), na grade local; positivo = direita
 */
public record TrackRow(List<Integer> wheels, boolean tense, boolean carried, boolean linked, double across) {
    /** Como as duas esteiras fazem curva. */
    public enum Steering {
        /** Nada chega ate elas, ou as duas estao presas no mesmo eixo. */
        NONE,
        /** Freia a de dentro: so vira andando. */
        BRAKE,
        /** Cada lado na sua velocidade, ate um para a frente e outro para tras: gira no lugar. */
        CROSS
    }

    /** Uma esteira sem apoio em cima raspa na estrutura; frouxa, ela serpenteia. */
    private static final double SAGGING = 1.4;
    private static final double LOOSE = 1.15;
    /** Frouxa, ela pula os dentes da motriz acima desta parte do que agarraria no chao, e se gasta mais. */
    private static final double SKIPS = 0.3;
    private static final double LOOSE_WEAR = 2.0;
    /** Ate este comprimento ela dispensa apoio em cima; depois, um a cada tantas rodas. */
    private static final int SHORT = 4;
    private static final int PER_CARRIER = 5;

    public TrackRow {
        wheels = List.copyOf(wheels);
        if (wheels.size() < 2) {
            throw new IllegalArgumentException("Esteira curta demais");
        }
    }

    static boolean carried(int length, long carriers) {
        return length <= SHORT || carriers >= length / PER_CARRIER;
    }

    /** Quantas vezes mais ela arrasta. */
    double drag() {
        return (carried ? 1.0 : SAGGING) * (tense ? 1.0 : LOOSE);
    }

    /** Parte da aderencia que a motriz consegue passar. */
    double holds() {
        return tense ? 1.0 : SKIPS;
    }

    double wear() {
        return tense ? 1.0 : LOOSE_WEAR;
    }
}
