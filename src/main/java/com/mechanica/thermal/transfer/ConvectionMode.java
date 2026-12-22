package com.mechanica.thermal.transfer;

/**
 * Coeficientes de conveccao h em W/(m²·K). Sao valores REPRESENTATIVOS escolhidos dentro das ordens de grandeza
 * usuais de cada regime; h real depende de geometria, velocidade e temperatura, que nao sao modeladas (gameplay).
 */
public enum ConvectionMode {
    /** Superficie sem fluido em contato (encostada em outro bloco, vacuo). */
    NONE(0.0),
    /** Ar parado, conveccao natural. */
    STILL_AIR(10.0),
    /** Ar soprado por ventilador ou superficie em movimento. */
    FORCED_AIR(60.0),
    /** Imerso em agua parada. */
    STILL_WATER(500.0),
    /** Agua em circulacao. */
    FLOWING_WATER(2500.0);

    private final double coefficient;

    ConvectionMode(double coefficient) {
        this.coefficient = coefficient;
    }

    public double coefficientWPerM2K() {
        return coefficient;
    }
}
