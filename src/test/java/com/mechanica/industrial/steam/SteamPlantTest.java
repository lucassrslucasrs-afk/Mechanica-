package com.mechanica.industrial.steam;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.mechanical.MechanicalNetwork;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import com.mechanica.thermal.steam.TurbineStep;
import com.mechanica.thermal.steam.VesselState;
import com.mechanica.thermal.steam.VesselStatus;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SteamPlantTest {
    private static final double TICK = 0.05;
    private static final double AMBIENT = 293.15;
    private static final double BUCKET_KG = 40.0;

    private static final class Coal implements FuelSupply {
        private boolean empty;

        @Override
        public Optional<FuelSpec> peek() {
            return empty ? Optional.empty() : Optional.of(new FuelSpec(FuelKind.COAL, 4.0e6));
        }

        @Override
        public void take() {}
    }

    private final Coal coal = new Coal();
    private final Boiler boiler = new Boiler(VesselState.EMPTY, FireboxState.EMPTY);

    private double heatUp() {
        assertEquals(BUCKET_KG, boiler.vessel().feedWater(BUCKET_KG, AMBIENT), 1.0e-9, "um balde precisa caber");
        double seconds = 0.0;
        while (boiler.vessel().pressure() < 0.9 * Boiler.WORKING_PRESSURE && seconds < 600.0) {
            boiler.tick(true, coal, AMBIENT, TICK);
            seconds += TICK;
        }
        return seconds;
    }

    @Test
    void reachesPressureInUnderThreeMinutesAndHoldsItThere() {
        double seconds = heatUp();
        assertTrue(seconds > 30.0 && seconds < 180.0, "" + seconds);
        double fuel = 0.0;
        for (int i = 0; i < 20 * 600; i++) {
            fuel += boiler.tick(true, coal, AMBIENT, TICK).fuelJoules();
        }
        assertEquals(VesselStatus.NORMAL, boiler.vessel().status());
        assertEquals(0.0, boiler.vessel().ventedKg());
        assertTrue(boiler.vessel().pressure() <= Boiler.WORKING_PRESSURE);
        assertTrue(fuel / 600.0 < 0.03 * Boiler.FUEL_WATTS, "parada, quase nao gasta: " + fuel / 600.0);
    }

    @Test
    void neverBurnsDry() {
        CombustionStep dry = boiler.tick(true, coal, AMBIENT, TICK);
        assertEquals(0.0, dry.fuelJoules());
        assertTrue(boiler.lowWater());
    }

    private record Plant(double shaftWatts, double fuelWatts, double steamKgPerS) {}

    /** Um minuto de media com a carga dada, depois de estabilizar. */
    private Plant run(Condenser condenser, int wetSides, double torque) {
        heatUp();
        SteamEngine engine = new SteamEngine(false);
        MechanicalNetwork shaft = new MechanicalNetwork(2);
        int node = shaft.addNode(NodeSpec.source(SteamEngine.TURBINE.torque(), 0.0, 1).withInertia(30.0).withLoad(new LoadProfile(torque, 0, 0)));
        double work = 0.0;
        double fuel = 0.0;
        double steam = 0.0;
        for (int i = 0; i < 20 * 360; i++) {
            shaft.advance(TICK);
            double before = boiler.vessel().massKg();
            TurbineStep step = engine.tick(boiler.vessel(), condenser == null ? null : condenser.vessel(), shaft.lastState(node).omega(), TICK);
            double used = before - boiler.vessel().massKg();
            shaft.setInputPower(node, step.inputWatts());
            boiler.vessel().feedWater(used, AMBIENT);
            double burned = boiler.tick(true, coal, AMBIENT, TICK).fuelJoules();
            if (condenser != null) {
                condenser.tick(wetSides, AMBIENT, TICK);
                condenser.vessel().drainWater(condenser.vessel().liquidKg() > 20.0 ? 1.0 : 0.0);
            }
            if (i >= 20 * 300) {
                work += torque * shaft.lastState(node).omega() * TICK;
                fuel += burned;
                steam += used;
            }
        }
        return new Plant(work / 60.0, fuel / 60.0, steam / 60.0);
    }

    @Test
    void outdoesSmallEnginesAndCondensingGivesMore() {
        Plant open = run(null, 0, 1400.0);
        assertTrue(open.shaftWatts > 30_000.0 && open.shaftWatts < 50_000.0, "" + open);
        assertTrue(open.shaftWatts < 0.25 * open.fuelWatts, "rendimento impossivel: " + open);
    }

    @Test
    void condenserAddsPower() {
        Plant cold = run(new Condenser(VesselState.EMPTY), 2, 1900.0);
        assertTrue(cold.shaftWatts > 44_000.0, "" + cold);
        assertTrue(cold.shaftWatts < 0.35 * cold.fuelWatts, "" + cold);
    }

    /** Sem carga, o regulador segura a rotacao que as maquinas aguentam. */
    @Test
    void governorHoldsTheSpeed() {
        assertEquals(1.0, SteamEngine.throttle(0.0));
        assertEquals(0.0, SteamEngine.throttle(40.0));
        Plant idle = run(null, 0, 20.0);
        assertTrue(idle.shaftWatts / 20.0 * 30.0 / Math.PI < 310.0, "" + idle);
        assertTrue(idle.steamKgPerS < 0.02, "" + idle);
    }

    /** No ar o condensador esquenta e solta pressao em vez de explodir. */
    @Test
    void dryCondenserVentsInsteadOfBursting() {
        Condenser hot = new Condenser(VesselState.EMPTY);
        run(hot, 0, 1000.0);
        assertTrue(hot.vessel().status() != VesselStatus.RUPTURED);
        assertTrue(hot.vessel().pressure() < 2.5e5);
    }
}
