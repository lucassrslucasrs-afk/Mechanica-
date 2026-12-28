package com.mechanica.structures.vehicle;

/**
 * Uma peca de oleo como esta agora.
 *
 * @param open so da valvula: parte da vazao que passa, de 0 a 1
 * @param liters so do reservatorio
 * @param dirt so do reservatorio: sujeira do oleo, de 0 a 1
 */
public record HydraulicSpec(HydraulicPart part, double open, double liters, double dirt) implements PartSpec {
    /** Quanto cabe num reservatorio (L). */
    public static final double CAPACITY = 100.0;

    public HydraulicSpec {
        if (part == null || !(open > 0.0 && open <= 1.0) || !(liters >= 0.0 && liters <= CAPACITY) || !(dirt >= 0.0 && dirt <= 1.0)) {
            throw new IllegalArgumentException("Peca hidraulica invalida");
        }
    }

    public HydraulicSpec(HydraulicPart part) {
        this(part, 1.0, 0.0, 0.0);
    }
}
