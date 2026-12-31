package com.mechanica.industrial.combustion;

/**
 * Classe de capacidade, pela potencia instalada e pelo tamanho do conjunto, nunca pelo formato: um M3 pode ser em linha,
 * em V ou deitado.
 */
public enum CapacityClass {
    /** Maquinas compactas. */
    M1(0.0, 0),
    /** Equipamentos industriais. */
    M2(60_000.0, 4),
    /** Fabricas. */
    M3(200_000.0, 8),
    /** Mineracao e infraestrutura. */
    M4(600_000.0, 16),
    /** Complexos industriais. */
    M5(1_500_000.0, 32);

    private final double watts;
    private final int cylinders;

    CapacityClass(double watts, int cylinders) {
        this.watts = watts;
        this.cylinders = cylinders;
    }

    /** A maior classe cuja potencia e cujo numero de cilindros o motor alcanca. */
    public static CapacityClass of(double watts, int cylinders) {
        CapacityClass out = M1;
        for (CapacityClass c : values()) {
            if (watts >= c.watts && cylinders >= c.cylinders) {
                out = c;
            }
        }
        return out;
    }
}
