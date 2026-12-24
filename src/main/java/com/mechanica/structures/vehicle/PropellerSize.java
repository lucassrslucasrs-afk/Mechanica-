package com.mechanica.structures.vehicle;

/** Tamanhos de helice. Quanto maior o disco, mais empuxo sai da mesma potencia. */
public enum PropellerSize implements PartSpec {
    SMALL(3, 150_000.0, 20.0),
    MEDIUM(5, 300_000.0, 40.0),
    /** Rotor de helicoptero. */
    LARGE(9, 900_000.0, 90.0);

    private final int diameter;
    private final double maxWatts;
    private final double massKg;

    PropellerSize(int diameter, double maxWatts, double massKg) {
        this.diameter = diameter;
        this.maxWatts = maxWatts;
        this.massKg = massKg;
    }

    /** Blocos. */
    public int diameter() {
        return diameter;
    }

    /** O que as pas aguentam. */
    public double maxWatts() {
        return maxWatts;
    }

    public double massKg() {
        return massKg;
    }
}
