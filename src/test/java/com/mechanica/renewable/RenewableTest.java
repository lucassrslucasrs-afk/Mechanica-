package com.mechanica.renewable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Vento, rotor e sol contra a fisica de livro. */
class RenewableTest {
    @Test
    void windGrowsWithHeightByTheLogLaw() {
        assertEquals(1.0, Wind.height(10.0), 1.0e-12);
        assertEquals(Math.log(500) / Math.log(100), Wind.height(50.0), 1.0e-12, "50 m: ln(50/0,1)/ln(10/0,1)");
        assertTrue(Wind.height(2.0) < 0.7, "perto do chao venta pouco");
        assertEquals(Wind.height(Wind.CEILING), Wind.height(500.0), 1.0e-12, "para de crescer la em cima");
    }

    @Test
    void windStaysInARealRangeAndChangesSlowly() {
        double min = 1e9;
        double max = 0;
        double sum = 0;
        int n = 0;
        for (long t = 0; t < 24_000 * 20; t += 100) {
            double v = Wind.speed(42L, t, 10.0, false, false, 0.0);
            min = Math.min(min, v);
            max = Math.max(max, v);
            sum += v;
            n++;
            double next = Wind.speed(42L, t + 20, 10.0, false, false, 0.0);
            assertTrue(Math.abs(next - v) < 1.5, "de um segundo para o outro nao muda muito: " + v + " -> " + next);
        }
        assertTrue(min > 1.0 && max < 16.0, "entre brisa e ventania: " + min + " a " + max);
        assertEquals(Wind.MEAN, sum / n, 1.5, "media perto de 6,5 m/s");
        assertTrue(Wind.speed(42L, 1000, 10, true, true, 0) > 1.7 * Wind.speed(42L, 1000, 10, false, false, 0), "tempestade venta mais");
        assertEquals(0.0, Wind.speed(42L, 1000, 10, false, false, 1.0), 1.0e-12, "todo fechado, sem vento");
    }

    @Test
    void rotorFollowsTheCubeAndStopsInAStorm() {
        WindRotor r = new WindRotor(4.0, 0.3, 1.0e9, 3.0, 25.0, 4.0);
        double p8 = r.watts(8.0);
        assertEquals(0.5 * 1.225 * Math.PI * 16 * 512 * 0.3, p8, 1.0e-6);
        assertEquals(8.0, r.watts(16.0) / p8, 1.0e-9, "o dobro do vento, oito vezes a potencia");
        assertEquals(0.0, r.watts(2.0), "abaixo da partida");
        assertEquals(0.0, r.watts(26.0), "acima do corte");
        WindRotor capped = new WindRotor(4.0, 0.3, 5_000.0, 3.0, 25.0, 4.0);
        assertEquals(5_000.0, capped.watts(20.0), 1.0e-9);
        assertEquals(5_000.0, capped.watts(capped.ratedWind() + 1.0e-6), 1.0e-3);
        assertEquals(4.0 * 8.0 / 4.0, r.omega(8.0), 1.0e-12, "ponta a 4 vezes o vento");
    }

    @Test
    void sunRisesPeaksAndSets() {
        assertEquals(0.0, Sun.fraction(0, false, false, false), 1.0e-9, "nascendo");
        assertEquals(1.0, Sun.fraction(6000, false, false, false), 1.0e-9, "meio-dia, deitado");
        assertEquals(0.0, Sun.fraction(18000, false, false, false), 1.0e-9, "meia-noite");
        double morning = Sun.fraction(2000, false, false, false);
        double tracked = Sun.fraction(2000, false, false, true);
        assertTrue(tracked > 1.3 * morning, "de manha quem segue o sol ganha bem mais: " + morning + " / " + tracked);
        assertEquals(0.3, Sun.fraction(6000, true, false, false), 1.0e-9, "chuva: so a luz difusa");
        assertEquals(0.0, Sun.trackerTilt(6000), 1.0e-12, "a pino, deitado");
    }
}
