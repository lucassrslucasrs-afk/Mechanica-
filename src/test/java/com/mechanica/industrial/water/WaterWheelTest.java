package com.mechanica.industrial.water;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.electrical.generator.Dynamo;
import com.mechanica.physics.power.DriveSolver;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.physics.power.OperatingPoint;
import org.junit.jupiter.api.Test;

class WaterWheelTest {
    /** Cachoeira de um bloco na borda: tres blocos contam por inteiro nas duas rodas. */
    private static double fall(WheelSize size, int u) {
        return size.cells().stream().filter(c -> c.u() == u).mapToDouble(c -> size.push(c, 0.0, -1.0, true)).sum();
    }

    private static double stream(WheelSize size, int v, double du) {
        return size.cells().stream().filter(c -> c.v() == v).mapToDouble(c -> size.push(c, du, 0.0, false)).sum();
    }

    @Test
    void oneWaterfallIsFullStrength() {
        for (WheelSize s : WheelSize.values()) {
            assertEquals(-1.0, WheelSize.strength(fall(s, s.radius())), 1.0e-9, s.name());
            assertEquals(1.0, WheelSize.strength(fall(s, -s.radius())), 1.0e-9, "do outro lado, gira ao contrario");
            assertEquals(0.0, fall(s, s.radius()) + fall(s, -s.radius()), 1.0e-9, "dos dois lados, trava");
            assertEquals(0.0, fall(s, 0), 1.0e-9, "em cima do cubo nao empurra");
        }
    }

    @Test
    void aStreamUnderneathIsHalfAsStrong() {
        for (WheelSize s : WheelSize.values()) {
            assertEquals(0.5, Math.abs(WheelSize.strength(stream(s, -s.radius(), 1.0))), 1.0e-9, s.name());
            assertEquals(-stream(s, -s.radius(), 1.0), stream(s, s.radius(), 1.0), 1.0e-9, "por cima, o sentido se inverte");
        }
    }

    /** A agua que cai de um lado e corre por baixo para o outro soma. */
    @Test
    void fallAndStreamAgree() {
        WheelSize s = WheelSize.SMALL;
        assertTrue(fall(s, 1) * stream(s, -1, -1.0) > 0.0);
    }

    @Test
    void wheelIsRoundAndHubIsFree() {
        assertEquals(8, WheelSize.SMALL.cells().size());
        assertEquals(20, WheelSize.LARGE.cells().size());
    }

    /** Ligado direto no gerador: rotacao de trabalho, com cada roda na sua capacidade. */
    @Test
    void wheelsDriveAGenerator() {
        assertTrue(amperes(WheelSize.SMALL, 1.0) > 12.0, "pequena: " + amperes(WheelSize.SMALL, 1.0));
        assertTrue(amperes(WheelSize.LARGE, 1.0) > 3.0 * amperes(WheelSize.SMALL, 1.0) - 5.0);
        assertTrue(amperes(WheelSize.SMALL, 0.5) > 3.0, "num riacho");
    }

    /** Maior corrente com pelo menos 100 V. */
    private static double amperes(WheelSize size, double strength) {
        double best = 0.0;
        for (double amps = 0.0; amps < 140.0; amps += 0.5) {
            LoadProfile load = new LoadProfile(Dynamo.MACHINE.coulombFrictionNm() + Dynamo.MACHINE.emfConstant() * amps, Dynamo.MACHINE.viscousFrictionNmSPerRad(), 0.0);
            OperatingPoint p = DriveSolver.solve(size.torque(), load, strength * size.torque().ratedInputPower());
            if (Dynamo.MACHINE.emf(p.omega()) >= 100.0) {
                best = amps;
            }
        }
        return best;
    }
}
