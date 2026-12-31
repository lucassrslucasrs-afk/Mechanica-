package com.mechanica.structures.vehicle;

/** Tamanhos de helice. Quanto maior o disco, mais empuxo sai da mesma potencia. */
public enum PropellerSize implements PartSpec, Rotor {
    SMALL(3, 150_000.0, 20.0),
    MEDIUM(5, 300_000.0, 40.0),
    /** Rotor de helicoptero. */
    LARGE(9, 900_000.0, 90.0),
    /** Helices de barco: so empurram dentro d'agua. */
    SCREW(1, 200_000.0, 40.0),
    LARGE_SCREW(3, 1_500_000.0, 350.0),
    /** Helice de navio: sete blocos de bronze para os motores grandes. */
    SHIP_SCREW(7, 12_000_000.0, 12_000.0);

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

    @Override
    public double diameterMeters() {
        return diameter;
    }

    @Override
    public boolean marine() {
        return this == SCREW || this == LARGE_SCREW || this == SHIP_SCREW;
    }

    /** O que as pas aguentam. */
    @Override
    public double maxWatts() {
        return maxWatts;
    }

    @Override
    public double massKg() {
        return massKg;
    }
}
