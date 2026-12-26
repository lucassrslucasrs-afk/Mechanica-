package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Amortecedores: seguram o balanco que a mola deixaria. A ordem nao muda: ela esta guardada nos blocos. */
public enum Damper {
    CONVENTIONAL(0.45, 1500, 5, 4000),
    REINFORCED(0.60, 4500, 12, 7000),
    /** A oleo, fechado: o mais macio de volta. */
    HYDRAULIC(0.80, 6000, 16, 6000),
    INDUSTRIAL(0.70, 24_000, 45, 12_000),
    /** Um clique escolhe entre macio, medio e duro. */
    ADJUSTABLE(0.60, 3500, 10, 5000);

    public static final int SETTINGS = 3;
    /** A partir daqui o painel avisa. */
    public static final double WORN = 0.8;
    private static final double[] SETTING = {0.5, 1.0, 1.6};
    /** Gasto de todo, sobra pouco. */
    private static final double LEFT = 0.15;

    private final double ratio;
    private final double ratedKg;
    private final double massKg;
    private final double lifeMeters;

    /** @param ratio amortecimento em relacao ao critico, ate o peso {@code ratedKg}; acima dele, cai */
    Damper(double ratio, double ratedKg, double massKg, double lifeMeters) {
        this.ratio = ratio;
        this.ratedKg = ratedKg;
        this.massKg = massKg;
        this.lifeMeters = lifeMeters;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_damper";
    }

    public double ratio() {
        return ratio;
    }

    public double ratedKg() {
        return ratedKg;
    }

    public double massKg() {
        return massKg;
    }

    double ratio(int setting, double restKg, double wear) {
        return ratio * (this == ADJUSTABLE ? SETTING[setting] : 1.0) * Math.min(1.0, ratedKg / Math.max(1.0, restKg)) * (1.0 - (1.0 - LEFT) * wear);
    }

    /** Desgaste por segundo. @param stroke velocidade com que sobe e desce (m/s) */
    double wear(double restKg, double stroke) {
        return stroke * Math.max(0.2, restKg / ratedKg) / lifeMeters;
    }
}
