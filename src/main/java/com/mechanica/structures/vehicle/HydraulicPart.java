package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Pecas de um circuito de oleo. O que se encosta se liga. */
public enum HydraulicPart {
    HOSE(6),
    /** Recebe o eixo do motor por tras e empurra o oleo. */
    PUMP(85),
    /** Guarda o oleo. */
    RESERVOIR(45),
    /** Segura a sujeira do oleo. */
    FILTER(15),
    /** Deixa passar so parte da vazao: o que vem depois dela anda mais devagar. */
    VALVE(12),
    /** Recebe o comando do painel e o leva, pelas mangueiras, a todas as juntas do circuito. */
    DISTRIBUTOR(40),
    /** O oleo gira o eixo dele. */
    MOTOR(60),
    /** No caminho da direcao: faz a forca pelo piloto. */
    STEERING(38);

    private final double massKg;

    HydraulicPart(double massKg) {
        this.massKg = massKg;
    }

    public double massKg() {
        return massKg;
    }

    /** Nome do bloco. */
    public String id() {
        return "hydraulic_" + name().toLowerCase(Locale.ROOT);
    }

    public String key() {
        return "vehicle.mechanica.oil." + name().toLowerCase(Locale.ROOT);
    }

    /** Tem uma ponta de eixo. */
    public boolean turns() {
        return this == PUMP || this == MOTOR;
    }

    /** As barras de direcao passam por ela. */
    public boolean steers() {
        return this == STEERING;
    }
}
