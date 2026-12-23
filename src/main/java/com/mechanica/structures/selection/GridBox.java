package com.mechanica.structures.selection;

/** Caixa de blocos, com as duas pontas incluidas. */
public record GridBox(GridPos min, GridPos max) {
    public GridBox {
        if (min.x() > max.x() || min.y() > max.y() || min.z() > max.z()) {
            throw new IllegalArgumentException("Caixa invertida: " + min + " " + max);
        }
    }

    /** Caixa entre dois cantos quaisquer. */
    public static GridBox between(GridPos a, GridPos b) {
        return new GridBox(new GridPos(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z())),
                new GridPos(Math.max(a.x(), b.x()), Math.max(a.y(), b.y()), Math.max(a.z(), b.z())));
    }

    public GridBox including(GridPos p) {
        return new GridBox(new GridPos(Math.min(min.x(), p.x()), Math.min(min.y(), p.y()), Math.min(min.z(), p.z())),
                new GridPos(Math.max(max.x(), p.x()), Math.max(max.y(), p.y()), Math.max(max.z(), p.z())));
    }

    public boolean contains(GridPos p) {
        return p.x() >= min.x() && p.x() <= max.x() && p.y() >= min.y() && p.y() <= max.y()
                && p.z() >= min.z() && p.z() <= max.z();
    }

    /** Cubo em volta de um bloco. */
    public static GridBox around(GridPos p, int reach) {
        return new GridBox(new GridPos(p.x() - reach, p.y() - reach, p.z() - reach), new GridPos(p.x() + reach, p.y() + reach, p.z() + reach));
    }

    /** Maior dimensao, em blocos. */
    public int extent() {
        return 1 + Math.max(max.x() - min.x(), Math.max(max.y() - min.y(), max.z() - min.z()));
    }
}
