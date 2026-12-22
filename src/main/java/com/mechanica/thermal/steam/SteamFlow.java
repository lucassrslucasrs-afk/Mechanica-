package com.mechanica.thermal.steam;

/** Porcao de agua ou vapor em transito. */
public record SteamFlow(double massKg, double enthalpyJPerKg) {
    public static final SteamFlow NONE = new SteamFlow(0.0, 0.0);

    public double joules() {
        return massKg * enthalpyJPerKg;
    }
}
