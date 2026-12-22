package com.mechanica.thermal.transfer;

/** Emissividade total (0..1) por acabamento. Valores representativos, nao medidos (gameplay). */
public enum SurfaceFinish {
    /** Ignora radiacao: a troca fica linear e mais barata de resolver. */
    NON_RADIATING(0.0),
    POLISHED_METAL(0.10),
    OXIDIZED_METAL(0.80),
    /** Pedra, tijolo, madeira, pintura fosca. */
    MATTE(0.90);

    private final double emissivity;

    SurfaceFinish(double emissivity) {
        this.emissivity = emissivity;
    }

    public double emissivity() {
        return emissivity;
    }
}
