package com.mechanica.industrial.steam;

import com.mechanica.physics.Constants;
import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.Firebox;
import com.mechanica.thermal.combustion.FireboxControl;
import com.mechanica.thermal.combustion.FireboxSpec;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelSupply;
import com.mechanica.thermal.steam.PressureRegulator;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.VesselSpec;
import com.mechanica.thermal.steam.VesselState;

/**
 * Caldeira: pouca agua e muito fogo, para chegar a pressao em um ou dois minutos. O fogo baixa sozinho perto da pressao de
 * trabalho e nem acende com pouca agua.
 */
public final class Boiler {
    public static final double FUEL_WATTS = 380_000.0;
    /** Pressao de trabalho (Pa). */
    public static final double WORKING_PRESSURE = 2.5e6;
    public static final VesselSpec VESSEL = new VesselSpec(0.07, 0.6, 0.15, 2.8e6, 3.0e-4, 4.0e6);
    private static final FireboxSpec FIREBOX = FireboxSpec.withAirRatio(FUEL_WATTS, 1.2, 600.0, 650.0);
    private static final PressureRegulator REGULATOR = new PressureRegulator(WORKING_PRESSURE, 2.0e5);
    /** Calor que escapa pela parede (W/K). */
    private static final double LOSS = 15.0;
    /** Metal que esquenta junto; so importa com o vaso quase vazio (J/K). */
    private static final double WALL_CAPACITY = 2.0e4;

    private final SteamVessel vessel;
    private final Firebox firebox;

    public Boiler(VesselState vessel, FireboxState fire) {
        this.vessel = new SteamVessel(VESSEL, vessel);
        this.firebox = new Firebox(FIREBOX, fire);
    }

    public SteamVessel vessel() {
        return vessel;
    }

    public FireboxState fire() {
        return firebox.state();
    }

    public boolean lowWater() {
        return vessel.liquidFraction() < VESSEL.lowLiquidFraction();
    }

    /** Pressao que a bomba precisa vencer. Fria, a caldeira respira o ar de fora em vez de ficar em vacuo. */
    public double feedPressure() {
        return Math.max(Constants.STANDARD_ATMOSPHERE, vessel.pressure());
    }

    /**
     * @param lit falso apaga o fogo
     * @return o que o fogo fez
     */
    public CombustionStep tick(boolean lit, FuelSupply supply, double ambientKelvin, double seconds) {
        double demand = lit && !lowWater() ? REGULATOR.demand(vessel.pressure()) : 0.0;
        CombustionStep step = firebox.step(seconds, vessel.kelvin(), WALL_CAPACITY + vessel.heatCapacity(),
                new FireboxControl(demand, demand), supply, ambientKelvin);
        vessel.addHeat(step.deliveredJoules() - LOSS * (vessel.kelvin() - ambientKelvin) * seconds);
        vessel.protect(seconds);
        return step;
    }
}
