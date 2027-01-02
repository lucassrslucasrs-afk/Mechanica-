package com.mechanica.backpack.propulsion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Modos de voo, limites de movimento e desgaste. */
class ModeAndWearTest {
    private static final double A = 0.12; // empuxo disponivel de 1,5x o peso

    @Test
    void ascentClimbsToItsSpeedAndStopsWhenReleased() {
        double vy = 0.0;
        for (int i = 0; i < 80; i++) {
            double[] a = ThrustMode.ASCENT.accel(true, false, 0, 0, 0, vy, 0, A, 0);
            vy = (ThrustMode.ASCENT.apply(0, vy, 0, a)[1] - ThrustMotion.GAME_GRAVITY) * 0.98; // a gravidade e o ar do jogo
        }
        assertTrue(vy > 0.15 && vy <= ThrustMode.ASCENT_SPEED + 0.02, "sobe a ~5 m/s: " + vy);
        assertEquals(0.0, ThrustMode.ASCENT.accel(false, false, 0, 0, 0, vy, 0, A, 0)[1], 0.0, "soltar corta");
    }

    @Test
    void horizontalHoldsAltitudeAndBrakeCatchesAFall() {
        double vy = -0.3;
        for (int i = 0; i < 60; i++) {
            double[] a = ThrustMode.HORIZONTAL.accel(false, false, 1, 0, 0, vy, 0, A, 0);
            vy = (ThrustMode.HORIZONTAL.apply(0, vy, 0, a)[1] - ThrustMotion.GAME_GRAVITY) * 0.98;
        }
        assertTrue(Math.abs(vy) < 0.05, "segura a altura: " + vy);
        double fall = -1.0;
        for (int i = 0; i < 60; i++) {
            double[] a = ThrustMode.BRAKE.accel(false, false, 0, 0, 0, fall, 0, A, 0);
            fall = (ThrustMode.BRAKE.apply(0, fall, 0, a)[1] - ThrustMotion.GAME_GRAVITY) * 0.98;
        }
        assertTrue(fall > ThrustMode.SAFE_FALL - 0.1, "freia a queda: " + fall);
    }

    @Test
    void limitsAndThrustNeverPullDown() {
        double[] a = ThrustMode.HORIZONTAL.accel(false, true, 0, 0, 0, 0.5, 0, A, 0);
        assertTrue(a[1] >= 0.0, "propulsor nao puxa para baixo");
        double[] fast = ThrustMode.ASCENT.apply(0.39, 0.49, 0, new double[] {0.1, 0.1, 0});
        assertTrue(Math.hypot(fast[0], fast[2]) <= 0.4 + 1e-9 && fast[1] <= ThrustMotion.MAX_UP, "limites de velocidade");
        double[] eco = ThrustMode.ECO.accel(true, false, 1, 0, 0, -1, 0, A, 0);
        assertTrue(Math.sqrt(eco[0] * eco[0] + eco[1] * eco[1]) <= A * 0.6 + 1e-9, "economia usa 60%");
        assertEquals(0.0, ThrustMode.BURST.accel(true, false, 0, 0, 0, 0, 0, A, 0)[1], 0.0, "impulso acabado nao empurra");
    }

    @Test
    void wearReducesPerformanceButNeverBreaks() {
        double[] w = {1.0, 1.0};
        for (int i = 0; i < 2400; i++) {
            w = PropulsionWear.step(PropulsionKind.FUEL, w[0], w[1], 1.0, false, false, false, 1.0);
        }
        assertEquals(0.0, w[0], 1e-9, "40 min a toda gastam a turbina");
        assertEquals(0.5, PropulsionWear.health(w[0], w[1]), 1e-9, "gasta, ainda da metade");
        double[] over = PropulsionWear.step(PropulsionKind.FUEL, 1.0, 1.0, 1.0, false, true, false, 60.0);
        double[] fine = PropulsionWear.step(PropulsionKind.FUEL, 1.0, 1.0, 1.0, false, false, false, 60.0);
        assertTrue(1.0 - over[0] > 5.0 * (1.0 - fine[0]), "sobrecarga gasta muito mais");
        double[] repaired = PropulsionWear.fieldRepair(0.1, 0.5);
        assertEquals(0.35, repaired[0], 1e-9);
        assertEquals(0.85, PropulsionWear.fieldRepair(0.8, 0.9)[0], 1e-9, "em campo ate 85%");
        assertEquals(1.0, PropulsionWear.health(0.5, 0.9), 1e-9);
    }
}
