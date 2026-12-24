package com.mechanica.structures.vehicle;

/** Tamanhos de roda. A maior sobe degraus mais altos e corre mais com o mesmo giro, mas empurra menos. */
public enum WheelSize {
    SMALL(1, 25.0, 0.020),
    /** Passa por cima de um bloco. */
    MEDIUM(2, 70.0, 0.016),
    LARGE(3, 160.0, 0.013);

    private final int diameter;
    private final double massKg;
    private final double rolling;

    WheelSize(int diameter, double massKg, double rolling) {
        this.diameter = diameter;
        this.massKg = massKg;
        this.rolling = rolling;
    }

    /** Blocos. */
    public int diameter() {
        return diameter;
    }

    /** m. */
    public double radius() {
        return 0.5 * diameter;
    }

    public double massKg() {
        return massKg;
    }

    /** Parte do peso que segura a roda ao rolar. */
    double rolling() {
        return rolling;
    }
}
