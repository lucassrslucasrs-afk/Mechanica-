package com.mechanica.structures.vehicle;

/** Tamanhos de motor de veiculo. Todos giram na mesma faixa; o que muda e a forca. */
public enum EngineSize implements PartSpec {
    COMPACT(100_000.0, 60.0, 128),
    STANDARD(300_000.0, 150.0, 256),
    HEAVY(900_000.0, 380.0, 640);

    private final double watts;
    private final double massKg;
    private final int tank;

    EngineSize(double watts, double massKg, int tank) {
        this.watts = watts;
        this.massKg = massKg;
        this.tank = tank;
    }

    public double watts() {
        return watts;
    }

    public double massKg() {
        return massKg;
    }

    /** Quantos carvoes cabem. */
    public int tank() {
        return tank;
    }
}
