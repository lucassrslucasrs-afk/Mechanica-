package com.mechanica.structures.vehicle;

import java.util.Locale;

/** Peca de uma esteira. Uma do lado da outra, na linha da frente do veiculo, elas formam um lado inteiro; as pontas viram a esteira. */
public enum TrackRole {
    /** Roda motriz: a unica que recebe o eixo do motor. */
    SPROCKET(0.75, 110, Suspension.FIRM, true),
    /** Roda guia. */
    IDLER(0.6, 80, Suspension.FIRM, true),
    /** Guia que estica a esteira: sem um, ela pula nos dentes da motriz com muita forca, e se gasta o dobro. */
    TENSIONER(0.5, 95, Suspension.FIRM, true),
    ROLLER(1.0, 75, Suspension.FIRM, false),
    /** Rolete com suspensao: acompanha o chao, mas aguenta menos. */
    SPRUNG_ROLLER(0.8, 100, Suspension.SOFT, false),
    /** Rolete superior, com um menor embaixo: numa esteira comprida, segura a parte de cima. */
    CARRIER(0.5, 70, Suspension.FIRM, false);

    private final double share;
    private final double massKg;
    private final Suspension suspension;
    private final boolean end;

    TrackRole(double share, double massKg, Suspension suspension, boolean end) {
        this.share = share;
        this.massKg = massKg;
        this.suspension = suspension;
        this.end = end;
    }

    /** Nome do bloco. */
    public String id() {
        return this == SPRUNG_ROLLER ? "sprung_track_roller" : "track_" + name().toLowerCase(Locale.ROOT);
    }

    /** Parte da carga da esteira que ela aguenta. */
    public double share() {
        return share;
    }

    public double massKg() {
        return massKg;
    }

    public Suspension suspension() {
        return suspension;
    }

    /** Serve de ponta: a esteira da a volta nela. */
    public boolean end() {
        return end;
    }
}
