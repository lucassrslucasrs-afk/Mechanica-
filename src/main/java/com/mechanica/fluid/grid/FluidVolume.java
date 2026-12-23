package com.mechanica.fluid.grid;

/** Quanto vale um balde. APROXIMACAO de jogo: 40 litros, para que dezesseis caibam num reservatorio de um metro. */
public final class FluidVolume {
    public static final double M3_PER_MB = 4.0e-5;
    /** Quilos de agua em 1 mB. */
    public static final double WATER_KG_PER_MB = 1000.0 * M3_PER_MB;

    private FluidVolume() {}
}
