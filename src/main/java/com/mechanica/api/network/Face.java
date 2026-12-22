package com.mechanica.api.network;

/** Face de um bloco, independente do Minecraft (espelha Direction; conversao no lado Minecraft). */
public enum Face {
    DOWN(Axis.Y),
    UP(Axis.Y),
    NORTH(Axis.Z),
    SOUTH(Axis.Z),
    WEST(Axis.X),
    EAST(Axis.X);

    private final Axis axis;

    Face(Axis axis) {
        this.axis = axis;
    }

    /** Face do lado contrario. */
    public Face opposite() {
        return switch (this) {
            case DOWN -> UP;
            case UP -> DOWN;
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case WEST -> EAST;
            case EAST -> WEST;
        };
    }

    /** Eixo perpendicular a esta face. */
    public Axis axis() {
        return axis;
    }
}
