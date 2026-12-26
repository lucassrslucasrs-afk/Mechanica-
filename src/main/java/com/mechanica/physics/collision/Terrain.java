package com.mechanica.physics.collision;

/** De que o chao e feito, para quem roda em cima dele. */
public enum Terrain {
    /** Piso feito por alguem: tijolo, concreto, tabuas. */
    ROAD(1.0, 0.0),
    /** Rocha crua: agarra, e rala o pneu. */
    ROCK(2.0, 0.004),
    /** Terra firme e grama; tambem o que nao tem outro nome. */
    DIRT(0.7, 0.0),
    /** Lama e terra arada: o pneu afunda. */
    MUD(0.4, 0.10),
    /** Areia, cascalho e neve: idem, e escorrega. */
    SAND(0.8, 0.08);

    private final double abrasion;
    private final double sinking;

    Terrain(double abrasion, double sinking) {
        this.abrasion = abrasion;
        this.sinking = sinking;
    }

    /** Quanto gasta um pneu, em relacao a uma estrada. */
    public double abrasion() {
        return abrasion;
    }

    /** Parte do peso que segura um pneu estreito e carregado, por afundar. */
    public double sinking() {
        return sinking;
    }
}
