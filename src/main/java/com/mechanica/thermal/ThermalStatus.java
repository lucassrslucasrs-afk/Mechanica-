package com.mechanica.thermal;

/** Situacao termica em relacao a temperatura maxima operacional do material. */
public enum ThermalStatus {
    NORMAL,
    /** De 80 % (em Kelvin) ate a maxima: alerta. */
    HOT,
    /** Acima da maxima operacional. */
    OVERHEATED;

    public static final double HOT_FRACTION = 0.8;

    public static ThermalStatus classify(double temperatureKelvin, double maxOperatingKelvin) {
        if (temperatureKelvin > maxOperatingKelvin) {
            return OVERHEATED;
        }
        return temperatureKelvin >= HOT_FRACTION * maxOperatingKelvin ? HOT : NORMAL;
    }
}
