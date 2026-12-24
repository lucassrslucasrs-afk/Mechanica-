package com.mechanica.structures.vehicle;

/** Dureza da mola de uma roda. */
public enum Suspension {
    NORMAL(0.15, 0.7, 3.0),
    /** Engole buracos, e balanca mais nas curvas. */
    SOFT(0.30, 0.5, 2.0),
    /** Quase nao inclina, e passa cada degrau para o veiculo. */
    FIRM(0.08, 0.9, 4.0);

    private final double sink;
    private final double damping;
    private final double maxLoad;

    Suspension(double sink, double damping, double maxLoad) {
        this.sink = sink;
        this.damping = damping;
        this.maxLoad = maxLoad;
    }

    /** Quanto a mola cede sob o peso normal (m). */
    double sink() {
        return sink;
    }

    /** Amortecimento em relacao ao critico: 1 = volta sem balancar. */
    double damping() {
        return damping;
    }

    /** Forca maxima em relacao ao peso normal: limita o salto quando o chao sobe de repente. */
    double maxLoad() {
        return maxLoad;
    }
}
