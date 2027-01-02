package com.mechanica.backpack.propulsion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Caldeira, turbina, ventoinhas, hibrida e o movimento. */
class PropulsionTest {
    private static final double KG = 130.0;
    private static final double HOVER = KG * ThrustMotion.G;
    private static final PropulsionSystem.Supply NONE = new PropulsionSystem.Supply(0.0, 0.0, 1.0, false, false);

    private static PropulsionSystem.Supply burner() {
        return new PropulsionSystem.Supply(0.0, 0.0, 1.0, true, false);
    }

    @Test
    void waterBoilsAtTheRightPressures() {
        assertEquals(1.013, SteamBoiler.bar(373.15), 0.01);
        assertEquals(1.98, SteamBoiler.bar(393.15), 0.03);
        assertEquals(12.0, SteamBoiler.bar(SteamBoiler.VALVE_K), 0.05);
        assertEquals(0.0, SteamBoiler.pressureFactor(1.9), 0.0);
        assertEquals(1.0, SteamBoiler.pressureFactor(6.0), 1e-9);
    }

    @Test
    void theBoilerNeedsTimeToHeatAndTheValveHoldsTheLimit() {
        PropulsionState s = PropulsionState.COLD.withWater(5.0).withBurn(1.0e9);
        int t = 0;
        var r = PropulsionSystem.step(PropulsionKind.STEAM, s, 1.0, burner(), false, 0.05);
        assertEquals(PropulsionSystem.Status.LOW_PRESSURE, r.status(), "fria nao empurra");
        assertEquals(0.0, r.thrust(), 0.0);
        while (SteamBoiler.bar(s.boilerK()) < SteamBoiler.MIN_BAR) {
            s = PropulsionSystem.step(PropulsionKind.STEAM, s, 0.0, burner(), false, 1.0).state();
            t++;
        }
        assertTrue(t > 60 && t < 180, "de 20 C a 2 bar em 1 a 3 min: " + t + " s");
        for (int i = 0; i < 1000; i++) {
            s = PropulsionSystem.step(PropulsionKind.STEAM, s, 0.0, burner(), false, 1.0).state();
        }
        assertTrue(SteamBoiler.bar(s.boilerK()) <= SteamBoiler.VALVE_BAR + 1e-6, "a valvula segura 12 bar");
        assertTrue(s.water() < 5.0, "a valvula solta vapor");
    }

    @Test
    void hoveringDrainsPressureAndWaterThenStops() {
        PropulsionState s = PropulsionState.COLD.withWater(5.0).withBurn(1.0e9);
        s = new PropulsionState(5.0, SteamBoiler.kelvinAt(10.0), 1.0e9, 0, 43e6, 293.15, 0);
        double want = HOVER / PropulsionKind.STEAM.maxThrust();
        int t = 0;
        while (t < 3600) {
            var r = PropulsionSystem.step(PropulsionKind.STEAM, s, want, burner(), false, 1.0);
            s = r.state();
            if (r.thrust() < HOVER - 1.0) {
                break;
            }
            t++;
        }
        assertTrue(t > 60 && t < 600, "paira de 1 a 10 min com a caldeira cheia: " + t + " s");
        assertTrue(t < 3600, "nao e ilimitado");
    }

    @Test
    void theTurbineSpoolsUpBurnsFuelAndProtectsItself() {
        PropulsionState s = PropulsionState.COLD.withTank(3.0, 43e6);
        var r = PropulsionSystem.step(PropulsionKind.FUEL, s, 1.0, NONE, false, 0.05);
        assertTrue(r.thrust() < 0.1 * PropulsionKind.FUEL.maxThrust(), "nao gira na hora: " + r.thrust());
        double hoverWant = HOVER / PropulsionKind.FUEL.maxThrust();
        int t = 0;
        boolean lim = false;
        while (s.tankKg() > 0.0 && t < 1000) {
            r = PropulsionSystem.step(PropulsionKind.FUEL, s, hoverWant, NONE, lim, 1.0);
            s = r.state();
            lim = r.limited();
            t++;
        }
        assertTrue(t > 60 && t < 200, "um galao paira ~1,5 min: " + t + " s");
        // a toda ela esquenta e a protecao corta para 60%
        s = PropulsionState.COLD.withTank(3.0, 43e6);
        lim = false;
        boolean cut = false;
        for (int i = 0; i < 60; i++) {
            r = PropulsionSystem.step(PropulsionKind.FUEL, s, 1.0, NONE, lim, 0.5);
            s = r.state();
            lim = r.limited();
            cut |= r.status() == PropulsionSystem.Status.OVERHEAT;
        }
        assertTrue(cut, "a toda por 30 s passa do limite");
        assertTrue(s.engineK() < 800.0, "a protecao segura a temperatura: " + s.engineK());
    }

    @Test
    void fansNeverPushForFree() {
        var empty = PropulsionSystem.step(PropulsionKind.ELECTRIC, PropulsionState.COLD, 1.0, new PropulsionSystem.Supply(6000.0, 0.0, 0.0, false, false), false, 0.05);
        assertEquals(0.0, empty.thrust(), 0.0);
        assertEquals(PropulsionSystem.Status.NO_ENERGY, empty.status());
        var weak = PropulsionSystem.step(PropulsionKind.ELECTRIC, PropulsionState.COLD, 1.0, new PropulsionSystem.Supply(1000.0, 1.0e6, 1.0, false, false), false, 0.05);
        assertEquals(1000.0 / 3.0, weak.thrust(), 1e-6, "1 kW de bateria da 333 N");
        assertEquals(1000.0 * 0.05, weak.electricJ(), 1e-6);
        assertTrue(ThrustMotion.twr(weak.thrust(), KG) < 1.0, "uma avancada sozinha nao segura o peso");
    }

    @Test
    void theHybridHasACeilingAndTheSecondSourceCovers() {
        var supply = new PropulsionSystem.Supply(10_000.0, 1.0e7, 1.0, false, false);
        PropulsionState s = PropulsionState.COLD.withTank(3.0, 43e6);
        var first = PropulsionSystem.step(PropulsionKind.HYBRID, s, 1.0, supply, false, 0.05);
        assertTrue(first.thrust() >= PropulsionSystem.HYBRID_FANS - 1.0, "as ventoinhas cobrem a turbina girando: " + first.thrust());
        boolean lim = false;
        for (int i = 0; i < 200; i++) {
            var r = PropulsionSystem.step(PropulsionKind.HYBRID, s, 1.0, supply, lim, 0.05);
            assertTrue(r.thrust() <= PropulsionKind.HYBRID.maxThrust() + 1e-6, "teto de 3,5 kN");
            s = r.state();
            lim = r.limited();
        }
        var low = PropulsionSystem.step(PropulsionKind.HYBRID, s, 0.3, new PropulsionSystem.Supply(10_000.0, 1.0e7, 0.5, false, false), false, 1.0);
        var full = PropulsionSystem.step(PropulsionKind.HYBRID, s, 0.3, new PropulsionSystem.Supply(10_000.0, 1.0e7, 0.95, false, false), false, 1.0);
        assertEquals(full.electricJ() - PropulsionSystem.ALTERNATOR_W, low.electricJ(), 1e-6, "com a bateria baixa, o alternador devolve 400 W");
        assertTrue(low.state().tankKg() < full.state().tankKg(), "e isso gasta combustivel");
    }

    @Test
    void thrustBecomesMotionByTheWeight() {
        double[] still = ThrustMotion.apply(0, 0, 0, HOVER, KG, true, 0, 0);
        assertEquals(ThrustMotion.GAME_GRAVITY, still[1], 1e-9, "empuxo igual ao peso cancela a gravidade do tick");
        double[] fast = ThrustMotion.apply(0, 0.49, 0, 10 * HOVER, KG, true, 0, 0);
        assertEquals(ThrustMotion.MAX_UP, fast[1], 1e-9);
        double[] side = ThrustMotion.apply(0.59, 0, 0, 10 * HOVER, KG, false, 1, 0);
        assertEquals(ThrustMotion.MAX_HORIZONTAL, side[0], 1e-9);
        assertEquals(0.0, side[1], 0.0, "andar nao sobe");
        assertFalse(ThrustMotion.twr(PropulsionKind.STEAM.maxThrust(), 160.0) > 1.0, "carregado demais, o vapor nao levanta");
        assertEquals(0.5, ThrustMotion.want(false, 1, 0, 1.0), 1e-9);
        assertEquals(0.5, ThrustMotion.want(true, 0, 0, 0.5), 1e-9);
    }
}
