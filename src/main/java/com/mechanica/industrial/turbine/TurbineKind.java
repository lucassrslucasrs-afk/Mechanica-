package com.mechanica.industrial.turbine;

import java.util.Locale;

/** O que a maquina e, pela alimentacao e pelo que gira o rotor. */
public enum TurbineKind {
    /** Vapor nas pas. */
    STEAM_TURBINE(TurbinePart.STEAM_INLET, TurbinePart.BLADES, 3000.0),
    /** Vapor nos pistoes: a maquina a vapor classica. */
    STEAM_ENGINE(TurbinePart.STEAM_INLET, TurbinePart.PISTON, 300.0),
    /** Queda d'agua nas pas. */
    HYDRAULIC(TurbinePart.WATER_INTAKE, TurbinePart.BLADES, 500.0),
    /** Gas quente da combustao nas pas. */
    GAS(TurbinePart.COMBUSTOR, TurbinePart.BLADES, 6000.0);

    private final TurbinePart feed;
    private final TurbinePart working;
    private final double rpm;

    TurbineKind(TurbinePart feed, TurbinePart working, double rpm) {
        this.feed = feed;
        this.working = working;
        this.rpm = rpm;
    }

    public TurbinePart feed() {
        return feed;
    }

    public TurbinePart working() {
        return working;
    }

    /** Giro do rotor de verdade, antes do redutor embutido (RPM). */
    public double rpm() {
        return rpm;
    }

    public boolean steam() {
        return feed == TurbinePart.STEAM_INLET;
    }

    public static TurbineKind of(TurbinePart feed, TurbinePart working) {
        for (TurbineKind k : values()) {
            if (k.feed == feed && k.working == working) {
                return k;
            }
        }
        return null;
    }

    public String translationKey() {
        return "turbine.mechanica.kind." + name().toLowerCase(Locale.ROOT);
    }
}
