package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Molas para encaixar numa suspensao. A ordem nao muda: ela esta guardada nos blocos. */
public enum Spring {
    LIGHT_COIL(Fit.COIL, 700, 0.22, 6, 3000),
    REINFORCED_COIL(Fit.COIL, 2200, 0.20, 14, 5000),
    /** Endurece quanto mais e apertada: aguenta ate o dobro sem bater no fim do curso. */
    PROGRESSIVE_COIL(Fit.COIL, 1800, 0.24, 12, 4000),
    HIGH_STRENGTH_COIL(Fit.COIL, 5500, 0.18, 20, 12_000),
    INDUSTRIAL_COIL(Fit.COIL, 16_000, 0.14, 60, 9000),
    LEAF_PACK(Fit.LEAF, 9000, 0.16, 45, 8000),
    TORSION_BAR(Fit.TORSION, 3500, 0.16, 12, 6000);

    /** Onde cada uma encaixa. */
    public enum Fit {
        COIL,
        LEAF,
        TORSION
    }

    /** Gasta de todo, a mola perde esta parte da forca. */
    private static final double TIRED = 0.5;
    /** Peso que a progressiva ainda segura, em relacao ao limite. */
    private static final double PROGRESSIVE = 2.0;
    private static final double GRAVITY = 9.80665;
    /** Com o dobro do limite em cima, ela acaba nestes segundos. */
    private static final double CREEP_SECONDS = 1200.0;

    private final Fit fit;
    private final double capacityKg;
    private final double travel;
    private final double massKg;
    private final double lifeMeters;

    /**
     * @param capacityKg peso que a aperta ate o curso todo
     * @param travel curso (m)
     * @param lifeMeters quanto ela sobe e desce, no limite de peso, ate acabar
     */
    Spring(Fit fit, double capacityKg, double travel, double massKg, double lifeMeters) {
        this.fit = fit;
        this.capacityKg = capacityKg;
        this.travel = travel;
        this.massKg = massKg;
        this.lifeMeters = lifeMeters;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Fit fit() {
        return fit;
    }

    public double capacityKg() {
        return capacityKg;
    }

    public double travel() {
        return travel;
    }

    public double massKg() {
        return massKg;
    }

    /** N/m, nova. */
    public double stiffness() {
        return capacityKg * GRAVITY / travel;
    }

    /** Peso que ela ainda segura sem ceder ate o fim (kg). @param wear de 0 a 1 */
    double holds(double wear) {
        return capacityKg * (1.0 - (1.0 - TIRED) * wear) * (this == PROGRESSIVE_COIL ? PROGRESSIVE : 1.0);
    }

    /** Dureza em relacao a dela solta, com este peso em cima. */
    double hardening(double restKg) {
        return this == PROGRESSIVE_COIL ? 0.7 + 0.8 * Math.min(PROGRESSIVE, restKg / capacityKg) : 1.0;
    }

    /** Desgaste por segundo. @param restKg peso parado, ja dividido pelo ganho da suspensao @param stroke velocidade com que sobe e desce (m/s) */
    double wear(double restKg, double stroke) {
        double load = restKg / (capacityKg * (this == PROGRESSIVE_COIL ? PROGRESSIVE : 1.0));
        return stroke * load * load * load / lifeMeters + Math.max(0.0, load - 1.0) / CREEP_SECONDS;
    }
}
