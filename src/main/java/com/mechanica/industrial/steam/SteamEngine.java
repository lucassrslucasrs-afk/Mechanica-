package com.mechanica.industrial.steam;

import com.mechanica.physics.Constants;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.thermal.steam.SteamTurbine;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.TurbineSpec;
import com.mechanica.thermal.steam.TurbineStep;

/** Turbina com redutor embutido e um regulador que fecha o vapor quando o eixo dispara. */
public final class SteamEngine {
    private static final double RATED_FLOW = 0.11;
    private static final double EFFICIENCY = 0.85;
    private static final double RATED_RPM = 240.0;
    private static final double TRIP_RPM = 420.0;
    public static final TurbineSpec TURBINE = TurbineSpec.rated(Boiler.WORKING_PRESSURE, Constants.STANDARD_ATMOSPHERE, RATED_FLOW, EFFICIENCY,
            RATED_RPM, TRIP_RPM);
    /** Entre estas rotacoes o regulador fecha aos poucos: sem carga, gira como um motor comum. */
    private static final double GOVERNOR_STARTS = 260.0;
    private static final double GOVERNOR_CLOSES = 300.0;

    private final SteamTurbine turbine;

    public SteamEngine(boolean tripped) {
        turbine = new SteamTurbine(TURBINE, tripped);
    }

    public boolean tripped() {
        return turbine.tripped();
    }

    static double throttle(double omega) {
        return Math.clamp((GOVERNOR_CLOSES - Rotation.radPerSecondToRpm(omega)) / (GOVERNOR_CLOSES - GOVERNOR_STARTS), 0.0, 1.0);
    }

    /** @param condenser nulo solta o vapor no ar */
    public TurbineStep tick(SteamVessel boiler, SteamVessel condenser, double omega, double seconds) {
        return turbine.run(boiler, condenser, omega, throttle(omega), seconds);
    }
}
