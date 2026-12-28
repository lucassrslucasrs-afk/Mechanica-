package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Pecas que dobram um veiculo: o que esta na frente delas se mexe em relacao ao que esta atras. */
public enum JointKind {
    /** Articulacao de chassi: o volante dobra o veiculo no meio. */
    CHASSIS("articulated_joint", Math.toRadians(40), 0.7, Double.POSITIVE_INFINITY, 180),
    /** Junta de braco: sobe e desce ou, deitada, vai para os lados. */
    ARM("arm_joint", Math.toRadians(90), 0.6, 80_000, 95),
    /** Base giratoria: gira sem fim o que esta em cima. */
    TURNTABLE("turntable", Double.POSITIVE_INFINITY, 0.8, 120_000, 220);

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

    /** Ate onde vai para cada lado (rad). */
    public double limit() {
        return limit;
    }

    /** rad/s. */
    public double rate() {
        return rate;
    }

    /** Peso que ela ergue (N m). */
    public double torque() {
        return torque;
    }

    public double massKg() {
        return massKg;
    }

    /** Eixo e barras de direcao atravessam o meio dela, por mais que ela dobre. */
    public boolean passes() {
        return this != ARM;
    }

    /** Quem manda e o volante, e nao as teclas do braco. */
    public boolean steered() {
        return this == CHASSIS;
    }

    public String key() {
        return "vehicle.mechanica.joint." + name().toLowerCase(Locale.ROOT);
    }
}
