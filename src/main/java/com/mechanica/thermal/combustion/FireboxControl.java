package com.mechanica.thermal.combustion;

/** Comandos do operador: alimentacao de combustivel e abertura de ar, de 0 a 1. */
public record FireboxControl(double feed, double air) {
    public static final FireboxControl FULL = new FireboxControl(1.0, 1.0);
    public static final FireboxControl OFF = new FireboxControl(0.0, 0.0);

    public FireboxControl {
        if (!(feed >= 0.0 && feed <= 1.0) || !(air >= 0.0 && air <= 1.0)) {
            throw new IllegalArgumentException("feed e air devem estar em [0, 1]: " + feed + ", " + air);
        }
    }
}
