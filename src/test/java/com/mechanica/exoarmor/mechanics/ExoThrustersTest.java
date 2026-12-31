package com.mechanica.exoarmor.mechanics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Capacitor, custo fisico, calor e trava dos propulsores. */
class ExoThrustersTest {
    @Test
    void costsComeFromTheMotion() {
        assertEquals(160 * 9.81 * 0.75 / 0.3, ExoThrusters.jumpCost(160, 0.75), 1e-9);
        assertEquals(0.5 * 160 * 25 / 0.3, ExoThrusters.dashCost(160, 5.0), 1e-9);
        assertEquals(160 * 9.81 * 1.0 * 2.0 / 0.3, ExoThrusters.hoverCost(160, 2.0), 1e-9);
    }

    @Test
    void capacitorLimitsAndRecharges() {
        ExoThrusters.State s = new ExoThrusters.State(15_000.0, 298.15, 0.0, false);
        double jump = ExoThrusters.jumpCost(160, 0.75);
        int jumps = 0;
        while (ExoThrusters.canFire(s, jump)) {
            s = ExoThrusters.fire(s, jump, 0.0);
            jumps++;
        }
        assertEquals(3, jumps, "15 kJ dao tres saltos de ~3,9 kJ");
        assertEquals(1000.0, ExoThrusters.wants(s, 1.0, 1.0), 1e-9, "recarga limitada a 1 kW");
        s = ExoThrusters.step(s, 1.0, 1000.0, 298.15, 0.0, 1.0);
        assertTrue(Math.abs(s.capacitor() - (15_000.0 - 3 * jump + 950.0)) < 1e-6, "950 J entraram: " + s.capacitor());
    }

    @Test
    void overheatLocksUntilItCools() {
        ExoThrusters.State s = new ExoThrusters.State(1.0e9, 298.15, 0.0, false);
        double hover = ExoThrusters.hoverCost(160, 0.25);
        int pulses = 0;
        while (ExoThrusters.canFire(s, hover)) {
            s = ExoThrusters.fire(s, hover, 0.25);
            pulses++;
        }
        assertTrue(s.locked() && s.kelvin() >= ExoThrusters.LOCK_KELVIN);
        assertTrue(pulses > 20 && pulses < 80, "planar ~" + pulses / 4.0 + " s ate travar");
        int seconds = 0;
        while (s.locked()) {
            s = ExoThrusters.step(s, 1.0, 0.0, 298.15, 0.0, 1.0);
            seconds++;
        }
        assertTrue(s.kelvin() <= ExoThrusters.UNLOCK_KELVIN);
        ExoThrusters.State hot = new ExoThrusters.State(0.0, ExoThrusters.LOCK_KELVIN, 0.0, true);
        int cooled = 0;
        while (hot.locked()) {
            hot = ExoThrusters.step(hot, 1.0, 0.0, 298.15, 4.0, 1.0);
            cooled++;
        }
        assertTrue(cooled < seconds, cooled + " < " + seconds);
        assertFalse(ExoThrusters.canFire(new ExoThrusters.State(1e9, 300, 0, true), 1.0));
    }
}
