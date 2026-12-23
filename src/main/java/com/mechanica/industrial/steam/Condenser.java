package com.mechanica.industrial.steam;

import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.VesselSpec;
import com.mechanica.thermal.steam.VesselState;

/** Condensador: vira agua o vapor que a turbina solta. Frio, puxa a turbina com vacuo. */
public final class Condenser {
    public static final VesselSpec VESSEL = new VesselSpec(0.4, 0.5, 0.0, 2.0e5, 1.0e-3, 5.0e5);
    /** Troca com o ar, e com cada lado encostado em agua (W/K). */
    private static final double AIR = 1500.0;
    private static final double WATER = 6000.0;

    private final SteamVessel vessel;

    public Condenser(VesselState state) {
        vessel = new SteamVessel(VESSEL, state);
    }

    public SteamVessel vessel() {
        return vessel;
    }

    /** Cheio de agua, nao recebe mais vapor ate alguem bombear. */
    public boolean full() {
        return vessel.liquidRoom() <= 0.0;
    }

    /** @param wetSides lados do bloco encostados em agua */
    public void tick(int wetSides, double ambientKelvin, double seconds) {
        double capacity = vessel.heatCapacity();
        if (capacity > 0.0) {
            double conductance = AIR + WATER * wetSides;
            vessel.addHeat(capacity * (ambientKelvin - vessel.kelvin()) * -Math.expm1(-conductance * seconds / capacity));
        }
        vessel.protect(seconds);
    }
}
