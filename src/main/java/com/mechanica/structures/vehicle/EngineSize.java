package com.mechanica.structures.vehicle;

/**
 * Tamanhos de motor de veiculo. Todos giram na mesma faixa; o que muda e a forca e o quanto gastam. O maior aproveita menos do carvao e
 * gasta mais so para girar: num carro leve, sai caro.
 */
public enum EngineSize implements PartSpec {
    COMPACT(100_000.0, 60.0, 128, 0.18, 0.04),
    /** Montado peca por peca: da mais trabalho e aproveita melhor o carvao. */
    ASSEMBLED(120_000.0, 90.0, 160, 0.22, 0.04),
    STANDARD(300_000.0, 150.0, 256, 0.15, 0.05),
    HEAVY(900_000.0, 380.0, 640, 0.13, 0.06);

    private final double watts;
    private final double massKg;
    private final int tank;
    private final double efficiency;
    private final double idle;

    EngineSize(double watts, double massKg, int tank, double efficiency, double idle) {
        this.watts = watts;
        this.massKg = massKg;
        this.tank = tank;
        this.efficiency = efficiency;
        this.idle = idle;
    }

    public double watts() {
        return watts;
    }

    public double massKg() {
        return massKg;
    }

    /** Parte da energia do carvao que chega ao eixo. */
    public double efficiency() {
        return efficiency;
    }

    /** Combustivel gasto por segundo (W). @param load parte da potencia em uso, de 0 a 1; em zero, so se mantem girando */
    public double fuelWatts(double load) {
        return watts * (idle + load) / efficiency;
    }

    /** Quantos carvoes cabem. */
    public int tank() {
        return tank;
    }
}
