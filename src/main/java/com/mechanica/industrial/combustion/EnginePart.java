package com.mechanica.industrial.combustion;

import java.util.Locale;

/** Pecas do motor montado. Cada uma e um bloco no mundo, com funcao propria. */
public enum EnginePart {
    /** Virabrequim: uma fila reta deles carrega os cilindros e leva a forca ate o acoplamento. */
    CRANKSHAFT(45.0),
    /** Cilindro com pistao e biela: encostado no virabrequim, de lado. */
    CYLINDER(35.0),
    /** Cabecote com vela: o motor vira a gasolina (ou biocombustivel). */
    SPARK_HEAD(12.0),
    /** Cabecote com injetor: o motor vira diesel (ou biocombustivel). */
    DIESEL_HEAD(15.0),
    /** Admissao: o ar de ate quatro cilindros. */
    INTAKE(6.0),
    /** Escape: os gases de ate quatro cilindros. */
    EXHAUST(8.0),
    /** Arrefecedor: tira calor do motor. */
    COOLER(18.0),
    /** Tanque: guarda o combustivel do motor. */
    FUEL_TANK(15.0),
    /** Motor de partida: encostado no virabrequim. */
    STARTER(10.0),
    /** Base: segura o motor e corta a vibracao. */
    MOUNT(25.0);

    private final double massKg;

    EnginePart(double massKg) {
        this.massKg = massKg;
    }

    public double massKg() {
        return massKg;
    }

    public boolean head() {
        return this == SPARK_HEAD || this == DIESEL_HEAD;
    }

    public String translationKey() {
        return "engine.mechanica.part." + name().toLowerCase(Locale.ROOT);
    }
}
