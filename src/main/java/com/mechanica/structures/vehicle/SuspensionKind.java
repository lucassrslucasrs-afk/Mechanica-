package com.mechanica.structures.vehicle;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Arquiteturas de suspensao: cada uma ganha em alguma coisa e perde em outra. */
public enum SuspensionKind {
    /** Um eixo inteirico: aguenta muito e mexe pouco. */
    RIGID(Spring.Fit.COIL, 1.6, 0.7, 60, 0.05, 0.0, true),
    INDEPENDENT(Spring.Fit.COIL, 1.0, 1.2, 35, 0.05, 0.0, false),
    /** Vira mais que as outras. */
    FRONT(Spring.Fit.COIL, 0.9, 1.2, 30, 0.05, 0.0, false),
    /** Nao vira, e aguenta mais. */
    REAR(Spring.Fit.COIL, 1.4, 1.0, 45, 0.05, 0.0, false),
    /** As laminas raspam uma na outra: amortece um pouco sozinha. */
    LEAF(Spring.Fit.LEAF, 1.0, 1.0, 40, 0.30, 0.0, true),
    /** Leve e baixa. */
    TORSION(Spring.Fit.TORSION, 1.0, 0.8, 22, 0.10, -0.15, false),
    /** Bolsa de ar: altura e nivel a vontade, com um compressor a bordo. */
    AIR(null, 1.0, 1.0, 40, 0.15, 0.0, false),
    /** Duas rodas seguidas numa balanca: repartem o peso e passam por cima de tudo. */
    ARTICULATED(Spring.Fit.COIL, 1.5, 1.6, 90, 0.05, 0.0, false),
    /** Cilindro com um gas por mola: como a de ar, para veiculos muito mais pesados, com o oleo de um circuito hidraulico. */
    HYDRAULIC(null, 1.0, 1.0, 80, 0.20, 0.0, false);

    /** Peso que uma bolsa segura com a pressao toda (kg), e quanto ela cede sob o peso, qualquer que seja (m). */
    public static final double BAG_KG = 14_000.0;
    static final double BAG_TRAVEL = 0.24;
    /** O mesmo de um cilindro com o oleo na pressao toda. */
    public static final double STRUT_KG = 45_000.0;
    private static final double SHARP = 1.3;

    private final Spring.Fit fit;
    private final double strength;
    private final double travel;
    private final double massKg;
    private final double friction;
    private final double drop;
    private final boolean solidAxle;

    /**
     * @param strength quanto mais que a mola sozinha ela aguenta
     * @param travel quanto do curso da mola ela aproveita
     * @param friction amortecimento proprio
     * @param drop quanto o veiculo fica mais alto (m)
     * @param solidAxle a roda do outro lado inclina junto num buraco
     */
    SuspensionKind(Spring.Fit fit, double strength, double travel, double massKg, double friction, double drop, boolean solidAxle) {
        this.fit = fit;
        this.strength = strength;
        this.travel = travel;
        this.massKg = massKg;
        this.friction = friction;
        this.drop = drop;
        this.solidAxle = solidAxle;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_suspension";
    }

    /** Molas que cabem nela, na ordem em que o bloco as guarda. */
    public List<Spring> springs() {
        return Arrays.stream(Spring.values()).filter(s -> s.fit() == fit).toList();
    }

    public double strength() {
        return strength;
    }

    public double travel() {
        return travel;
    }

    /** Sem mola: o que a segura e pressao, e da para mudar a altura. */
    boolean pressed() {
        return this == AIR || this == HYDRAULIC;
    }

    /** Peso que ela segura com a pressao toda (kg); so das que tem pressao. */
    double pressedKg() {
        return this == HYDRAULIC ? STRUT_KG : BAG_KG;
    }

    public double massKg() {
        return massKg;
    }

    double friction() {
        return friction;
    }

    double drop() {
        return drop;
    }

    boolean solidAxle() {
        return solidAxle;
    }

    /** Quanto ela multiplica o volante. */
    double steer() {
        return this == FRONT ? SHARP : 1.0;
    }

    public boolean steers() {
        return this != REAR;
    }
}
