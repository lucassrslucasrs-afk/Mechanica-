package com.mechanica.structures.body;

/** Massa de um bloco. */
public final class BlockMass {
    /** Densidade estimada para dureza zero (kg/m³). Valores de GAMEPLAY, so para blocos sem material definido. */
    static final double BASE_DENSITY = 300.0;
    static final double DENSITY_PER_HARDNESS = 800.0;
    static final double MAX_ESTIMATED_DENSITY = 5000.0;
    /** Volume minimo considerado (m³): uma tocha tambem pesa. */
    static final double MIN_VOLUME = 0.005;

    private BlockMass() {}

    /** Densidade aproximada pela dureza do bloco no jogo (terra 0,5 -> 700; pedra 1,5 -> 1500). */
    public static double estimatedDensity(double hardness) {
        return Math.min(MAX_ESTIMATED_DENSITY, BASE_DENSITY + DENSITY_PER_HARDNESS * Math.max(0.0, hardness));
    }

    /** @param volumeM3 volume ocupado pela forma do bloco, limitado a um bloco inteiro */
    public static double of(double densityKgPerM3, double volumeM3) {
        if (!(densityKgPerM3 > 0.0) || !Double.isFinite(densityKgPerM3) || !Double.isFinite(volumeM3)) {
            throw new IllegalArgumentException("Densidade ou volume invalido: " + densityKgPerM3 + ", " + volumeM3);
        }
        return densityKgPerM3 * Math.min(1.0, Math.max(MIN_VOLUME, volumeM3));
    }
}
