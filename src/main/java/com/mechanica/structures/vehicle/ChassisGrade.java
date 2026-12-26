package com.mechanica.structures.vehicle;

/** Tipos de chassi: quanto pesam, que carga aguentam e quanto demoram para entortar. */
public enum ChassisGrade {
    LIGHT(25, 40_000, 1.0),
    MEDIUM(60, 110_000, 1.0),
    HEAVY(140, 300_000, 1.5),
    /** Nem tao forte quanto pesa, mas aguenta pancada: quase nao entorta. */
    REINFORCED(180, 400_000, 6.0),
    INDUSTRIAL(450, 1_200_000, 2.0),
    /** Viga que se liga aos vizinhos; chapas a reforcam. */
    MODULAR(18, 30_000, 1.0),
    MODULAR_IRON(45, 90_000, 1.0),
    MODULAR_STEEL(110, 240_000, 1.5);

    /** Forca que sobra depois de entortar. */
    private static final double BENT = 0.35;
    private static final double GRAVITY = 9.80665;

    private final double massKg;
    private final double strengthNm;
    private final double toughness;

    ChassisGrade(double massKg, double strengthNm, double toughness) {
        this.massKg = massKg;
        this.strengthNm = strengthNm;
        this.toughness = toughness;
    }

    public double massKg() {
        return massKg;
    }

    /** Momento que uma fileira de um bloco aguenta sem dobrar (N m). */
    public double strengthNm(boolean bent) {
        return bent ? BENT * strengthNm : strengthNm;
    }

    /** Quantas vezes mais que um comum ele demora para entortar. */
    public double toughness() {
        return toughness;
    }

    /** Peso espalhado que uma fileira segura entre dois apoios (t). @param span distancia entre eles (m) */
    public double tons(double span) {
        return 8.0 * strengthNm / (GRAVITY * span) / 1000.0;
    }
}
