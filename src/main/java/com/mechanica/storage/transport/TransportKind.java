package com.mechanica.storage.transport;

import java.util.List;

/** Tipos de transportador: por onde recebem, por onde entregam e quanto custam ao eixo. */
public enum TransportKind {
    CONVEYOR("conveyor"),
    /** Sobe; no topo, entrega na frente. */
    ELEVATOR("item_elevator"),
    /** Desce por gravidade, sem eixo. */
    CHUTE("item_chute"),
    /** O que esta no filtro segue em frente; o resto sai pelos lados. */
    SORTER("sorter"),
    /** Reveza entre a frente e os lados. */
    SPLITTER("splitter");

    /** O chamador recusa. */
    public static final double REFUSED = -1.0;
    private static final double MIDDLE = 0.5;
    private static final double LOW = 0.25;
    private static final List<Side> THREE_WAYS = List.of(Side.FRONT, Side.RIGHT, Side.LEFT);

    private final String id;

    TransportKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean powered() {
        return this != CHUTE;
    }

    public boolean vertical() {
        return this == ELEVATOR || this == CHUTE;
    }

    /** Posicao em que entra um pacote vindo daquele lado, ou {@link #REFUSED}. */
    public double entry(Side from) {
        return switch (this) {
            case CONVEYOR -> switch (from) {
                case BACK -> 0.0;
                case LEFT, RIGHT, ABOVE -> MIDDLE;
                case FRONT, BELOW -> REFUSED;
            };
            case ELEVATOR -> switch (from) {
                case BELOW -> 0.0;
                case BACK, LEFT, RIGHT -> LOW;
                case FRONT, ABOVE -> REFUSED;
            };
            case CHUTE -> switch (from) {
                case ABOVE -> 0.0;
                case FRONT, BACK, LEFT, RIGHT -> LOW;
                case BELOW -> REFUSED;
            };
            case SORTER, SPLITTER -> switch (from) {
                case BACK -> 0.0;
                case ABOVE -> MIDDLE;
                case FRONT, LEFT, RIGHT, BELOW -> REFUSED;
            };
        };
    }

    /**
     * Saidas a tentar, em ordem.
     *
     * @param continues ha outro igual logo adiante, no sentido vertical
     * @param matches o pacote esta no filtro
     * @param turn vez do distribuidor
     */
    public List<Side> exits(boolean continues, boolean matches, int turn) {
        return switch (this) {
            case CONVEYOR -> List.of(Side.FRONT);
            case ELEVATOR -> List.of(continues ? Side.ABOVE : Side.FRONT);
            case CHUTE -> List.of(Side.BELOW);
            case SORTER -> matches ? List.of(Side.FRONT) : List.of(Side.LEFT, Side.RIGHT);
            case SPLITTER -> {
                int first = Math.floorMod(turn, THREE_WAYS.size());
                yield List.of(THREE_WAYS.get(first), THREE_WAYS.get((first + 1) % THREE_WAYS.size()), THREE_WAYS.get((first + 2) % THREE_WAYS.size()));
            }
        };
    }

    /** Tem mais de uma saida: um pacote com destino segue a rota dele em vez da regra do bloco. */
    public boolean branches() {
        return this == SORTER || this == SPLITTER;
    }

    /** Todas as saidas possiveis. */
    public List<Side> reach(boolean continues) {
        return branches() ? THREE_WAYS : exits(continues, true, 0);
    }

    /** Vez seguinte do distribuidor, depois de entregar por {@code used}. */
    public static int turnAfter(Side used) {
        return THREE_WAYS.indexOf(used) + 1;
    }
}
