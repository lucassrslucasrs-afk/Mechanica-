package com.mechanica.physics.math;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class IntegratorsTest {
    private static double rk4Decay(double dt) {
        double y = 1.0;
        int n = (int) Math.round(1.0 / dt);
        for (int i = 0; i < n; i++) {
            y = Integrators.rk4((t, v) -> -v, i * dt, y, dt);
        }
        return Math.abs(y - Math.exp(-1.0));
    }

    @Test
    void rk4IsFourthOrderAndAccurate() {
        double e1 = rk4Decay(0.1);
        double e2 = rk4Decay(0.05);
        assertTrue(e1 < 1e-6, "erro RK4: " + e1);
        double order = Math.log(e1 / e2) / Math.log(2.0);
        assertTrue(order > 3.8 && order < 4.2, "ordem observada: " + order);
    }

    @Test
    void rk4VectorFormMatchesScalarForm() {
        double[] y = {1.0, 0.0}; // oscilador x'' = -x : y0 = x, y1 = v
        double dt = 0.01;
        for (int i = 0; i < 628; i++) {
            Integrators.rk4((t, s, d) -> { d[0] = s[1]; d[1] = -s[0]; }, i * dt, y, dt);
        }
        // t = 6,28 ~ 2 pi: volta perto do inicio
        assertEquals(Math.cos(6.28), y[0], 1e-9);
        assertEquals(-Math.sin(6.28), y[1], 1e-9);
    }

    @Test
    void verletIsSecondOrderAndKeepsEnergy() {
        double dt = 0.01;
        double x = 1.0, v = 0.0;
        double e0 = 0.5 * v * v + 0.5 * x * x;
        double maxDrift = 0;
        for (int i = 0; i < 100000; i++) { // 1000 s
            Integrators.PosVel s = Integrators.velocityVerlet(x, v, p -> -p, dt);
            x = s.x();
            v = s.v();
            maxDrift = Math.max(maxDrift, Math.abs(0.5 * v * v + 0.5 * x * x - e0));
        }
        assertTrue(maxDrift < 1e-4, "deriva de energia: " + maxDrift);
        // ordem 2: erro em t=1 cai ~4x ao dividir dt por 2
        double e1 = verletError(0.02), e2 = verletError(0.01);
        double order = Math.log(e1 / e2) / Math.log(2.0);
        assertTrue(order > 1.8 && order < 2.2, "ordem observada: " + order);
    }

    private static double verletError(double dt) {
        double x = 1.0, v = 0.0;
        int n = (int) Math.round(1.0 / dt);
        for (int i = 0; i < n; i++) {
            Integrators.PosVel s = Integrators.velocityVerlet(x, v, p -> -p, dt);
            x = s.x();
            v = s.v();
        }
        return Math.abs(x - Math.cos(1.0));
    }

    @Test
    void semiImplicitEulerKeepsOscillatorBounded() {
        double dt = 0.05;
        double x = 1.0, v = 0.0;
        double e0 = 0.5 * x * x;
        double maxE = 0, minE = 1e9;
        for (int i = 0; i < 200000; i++) {
            Integrators.PosVel s = Integrators.semiImplicitEuler(x, v, -x, dt);
            x = s.x();
            v = s.v();
            double e = 0.5 * v * v + 0.5 * x * x;
            maxE = Math.max(maxE, e);
            minE = Math.min(minE, e);
        }
        assertTrue(maxE < 1.1 * e0 && minE > 0.9 * e0, "energia fora da faixa: " + minE + " .. " + maxE);
    }

    @Test
    void constantAccelerationIsExactForEulerSemiImplicitVelocity() {
        // v(t) = a t exatamente; x tem erro O(dt)
        double x = 0, v = 0;
        for (int i = 0; i < 100; i++) {
            Integrators.PosVel s = Integrators.semiImplicitEuler(x, v, 2.0, 0.01);
            x = s.x();
            v = s.v();
        }
        assertEquals(2.0, v, 1e-12);
        assertEquals(1.0, x, 0.02);
    }
}
