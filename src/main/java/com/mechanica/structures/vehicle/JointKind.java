package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Pecas que dobram um veiculo: o que esta na frente delas se mexe em relacao ao que esta atras. */
public enum JointKind {
    /** Articulacao de chassi: o volante dobra o veiculo no meio. */
    CHASSIS("articulated_joint", Math.toRadians(40), 0.7, Double.POSITIVE_INFINITY, 180),
    /** Junta de braco: sobe e desce ou, deitada, vai para os lados. */
    ARM("arm_joint", Math.toRadians(90), 0.6, 80_000, 95),
    /** Base giratoria: gira sem fim o que esta em cima. */
    TURNTABLE("turntable", Double.POSITIVE_INFINITY, 0.8, 120_000, 220),
    /** Cilindro hidraulico: empurra em linha reta o que esta na frente. Metros e newtons, em vez de radianos e N m. */
    CYLINDER("hydraulic_cylinder", 2.0, 0.6, 0.0, 120);

    /** Com o oleo na pressao cheia: forca de um cilindro (N) e torque de um braco e de uma base (N m). */
    private static final double PUSH = 220_000;
    private static final double ARM_OIL = 240_000;
    private static final double TURNTABLE_OIL = 150_000;

    private final String id;
    private final double limit;
    private final double rate;
    private final double torque;
    private final double massKg;

    JointKind(String id, double limit, double rate, double torque, double massKg) {
        this.id = id;
        this.limit = limit;
        this.rate = rate;
        this.torque = torque;
        this.massKg = massKg;
    }

    /** Nome do bloco. */
    public String id() {
        return id;
    }

    /** Ate onde vai (rad ou m). */
    public double limit() {
        return limit;
    }

    /** Ate onde vai para o outro lado; um cilindro e montado recolhido. */
    public double least() {
        return this == CYLINDER ? 0.0 : -limit;
    }

    /** Anda em linha reta. */
    public boolean slides() {
        return this == CYLINDER;
    }

    /** So o oleo a move. */
    public boolean needsOil() {
        return this == CYLINDER;
    }

    /** Peso que ela ergue com o oleo na pressao cheia. */
    public double oilTorque() {
        return this == CYLINDER ? PUSH : this == ARM ? ARM_OIL : TURNTABLE_OIL;
    }

    /** Oleo que ela toma na velocidade toda (L/s): a forca e a pressao dizem o tamanho do pistao. */
    double flow() {
        return Hydraulics.LITERS * oilTorque() * rate / Hydraulics.PRESSURE;
    }

    /** rad/s ou m/s. */
    public double rate() {
        return rate;
    }

    /** Peso que ela ergue com um eixo do motor (N m); zero se so o oleo a move. */
    public double torque() {
        return torque;
    }

    public double massKg() {
        return massKg;
    }

    /** Eixo e barras de direcao atravessam o meio dela, por mais que ela dobre. */
    public boolean passes() {
        return this == CHASSIS || this == TURNTABLE;
    }

    /** Quem manda e o volante, e nao as teclas do braco. */
    public boolean steered() {
        return this == CHASSIS;
    }

    public String key() {
        return "vehicle.mechanica.joint." + name().toLowerCase(Locale.ROOT);
    }
}
