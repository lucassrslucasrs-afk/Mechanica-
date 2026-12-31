package com.mechanica.thermal.combustion;

/**
 * Familia de combustivel. O poder calorifico decide a temperatura da chama (quanto menor, mais massa de gas por
 * joule). Valores REPRESENTATIVOS das ordens de grandeza usuais; blaze e lava sao gameplay.
 */
public enum FuelKind {
    COAL(28.0e6, 0.0),
    CHARCOAL(30.0e6, 0.0),
    /** Madeira, bambu, alga seca e qualquer combustivel sem familia propria (inclusive de outros mods). */
    BIOMASS(16.0e6, 0.0),
    BLAZE(45.0e6, 0.0),
    /** Nao queima: cede calor por contato, sem ar nem fumaca, e nao aquece nada acima da propria temperatura. */
    LAVA(0.0, 1400.0),
    /** Combustiveis liquidos dos motores montados: gasolina (vela), diesel (injetor) e biocombustivel (os dois). */
    GASOLINE(46.0e6, 0.0),
    DIESEL(45.0e6, 0.0),
    BIOFUEL(37.0e6, 0.0);

    private final double heatingValue;
    private final double contactKelvin;

    FuelKind(double heatingValue, double contactKelvin) {
        this.heatingValue = heatingValue;
        this.contactKelvin = contactKelvin;
    }

    public boolean burns() {
        return heatingValue > 0.0;
    }

    /** Poder calorifico (J/kg); so para os que queimam. */
    public double heatingValueJPerKg() {
        if (!burns()) {
            throw new IllegalStateException(this + " nao queima");
        }
        return heatingValue;
    }

    /** Temperatura da fonte quente (K); so para os que nao queimam. */
    public double contactKelvin() {
        if (burns()) {
            throw new IllegalStateException(this + " queima; a temperatura depende do ar");
        }
        return contactKelvin;
    }
}
