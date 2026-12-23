package com.mechanica.industrial.heavy;

/** Tamanho da cava, pelo numero de armacoes instaladas no braco. */
public enum ExcavatorSize {
    SMALL(3, 4, 4, 3),
    MEDIUM(5, 6, 5, 5),
    LARGE(7, 8, 7, 6);

    private final int side;
    private final int depth;
    private final int boom;
    private final int stick;

    ExcavatorSize(int side, int depth, int boom, int stick) {
        this.side = side;
        this.depth = depth;
        this.boom = boom;
        this.stick = stick;
    }

    public static ExcavatorSize of(int frames) {
        return values()[Math.clamp(frames, 0, values().length - 1)];
    }

    /** Lado da cava quadrada (blocos). */
    public int side() {
        return side;
    }

    public int depth() {
        return depth;
    }

    /** Comprimento da lanca (m). */
    public int boom() {
        return boom;
    }

    public int stick() {
        return stick;
    }

    public int cells() {
        return side * side * depth;
    }
}
