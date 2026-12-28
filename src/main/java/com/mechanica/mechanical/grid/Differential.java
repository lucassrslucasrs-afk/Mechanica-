package com.mechanica.mechanical.grid;

import java.util.Locale;

/** Caixas que repartem a rotacao entre dois lados. Numa fabrica todas giram os dois lados juntas; num veiculo, cada uma reparte a forca do jeito dela. */
public enum Differential {
    /** Os dois lados fazem sempre a mesma forca: se uma roda patina, a outra fica com a mesma pouca forca. */
    OPEN(0.5, 0.97, 25_000, 60),
    /** Uma tecla prende um lado no outro: puxa com a roda que agarra, mas vira menos e gasta pneu na curva. */
    LOCKABLE(0.5, 0.97, 45_000, 95),
    /** Discos seguram a roda que dispara: o outro lado faz ate tres vezes mais forca. Reduz bastante. */
    INDUSTRIAL(0.25, 0.96, 250_000, 320),
    /** Entre dois eixos: a parte de cada um se escolhe, e o que um nao usa vai para o outro. Aceita rodas de tamanhos diferentes na frente e atras. */
    DISTRIBUTOR(1.0, 0.97, 60_000, 110),
    /** Engrenagens fixas entre dois eixos, com reduzida. */
    TRANSFER_CASE(1.0, 0.96, 60_000, 120),
    /** Para esteiras: o volante soma num lado a rotacao que tira do outro, e o veiculo gira ate parado. */
    TRACK(0.5, 0.96, 150_000, 210);

    /** Partes que o distribuidor manda para um dos lados. */
    public static final double[] SPLITS = {0.5, 0.6, 0.7, 0.3, 0.4};
    /** Relacao da caixa de transferencia na reduzida. */
    public static final double LOW_RANGE = 0.4;
    /** Quantas vezes mais forca o lado que agarra recebe no industrial. */
    public static final double BIAS = 3.0;

    private final double ratio;
    private final double efficiency;
    private final double inputNm;
    private final double massKg;

    Differential(double ratio, double efficiency, double inputNm, double massKg) {
        this.ratio = ratio;
        this.efficiency = efficiency;
        this.inputNm = inputNm;
        this.massKg = massKg;
    }

    public String id() {
        return switch (this) {
            case OPEN, LOCKABLE, INDUSTRIAL, TRACK -> name().toLowerCase(Locale.ROOT) + "_differential";
            case DISTRIBUTOR -> "torque_distributor";
            case TRANSFER_CASE -> "transfer_case";
        };
    }

    /** Rotacao das saidas dividida pela da entrada. */
    public double ratio() {
        return ratio;
    }

    public double efficiency() {
        return efficiency;
    }

    public double inputNm() {
        return inputNm;
    }

    public double massKg() {
        return massKg;
    }

    /** Fica entre as rodas de um eixo, e nao entre dois eixos. */
    public boolean axle() {
        return this == OPEN || this == LOCKABLE || this == INDUSTRIAL || this == TRACK;
    }
}
