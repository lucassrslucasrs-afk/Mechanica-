package com.mechanica.materials.strength;

/** Secao transversal circular MACICA (eixos, pinos, hastes). Raio em metros. */
public record CircularSection(double radiusMeters) {
    public static final double MIN_RADIUS_M = 0.001;
    public static final double MAX_RADIUS_M = 2.0;

    public CircularSection {
        if (!(radiusMeters >= MIN_RADIUS_M && radiusMeters <= MAX_RADIUS_M)) {
            throw new IllegalArgumentException("Raio fora de [" + MIN_RADIUS_M + ", " + MAX_RADIUS_M + "] m: " + radiusMeters);
        }
    }

    /** Area A = pi r², em m². */
    public double areaSquareMeters() {
        return Math.PI * radiusMeters * radiusMeters;
    }

    /** Modulo de torcao (J/r) = pi r³ / 2, em m³: tensao de cisalhamento tau = T / (J/r). */
    public double torsionSectionModulusCubicMeters() {
        return Math.PI * radiusMeters * radiusMeters * radiusMeters / 2.0;
    }
}
