package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IgnitionTest {
    private static final double DT = 0.05;

    private static double secondsToCatch(EngineSize size) {
        Ignition i = new Ignition();
        i.turnKey(size.watts());
        int ticks = 0;
        while (!i.running() && ticks < 200) {
            assertTrue(i.cranking());
            i.tick(true, DT);
            ticks++;
        }
        assertFalse(i.cranking());
        return ticks * DT;
    }

    @Test
    void biggerEnginesTakeLongerToCatch() {
        assertEquals(0.8, secondsToCatch(EngineSize.COMPACT), 0.06);
        assertEquals(1.15, secondsToCatch(EngineSize.STANDARD), 0.06);
        assertEquals(2.2, secondsToCatch(EngineSize.HEAVY), 0.06);
        assertEquals(3.0, Ignition.crankSeconds(1.0e9));
    }

    @Test
    void withoutFuelItTurnsButDoesNotCatch() {
        Ignition i = new Ignition();
        i.turnKey(100_000);
        i.tick(false, DT);
        assertTrue(i.cranking() && !i.failed());
        for (int t = 0; t < 20; t++) {
            i.tick(false, DT);
        }
        assertTrue(!i.running() && !i.cranking() && i.failed());
        for (int t = 0; t < 140; t++) {
            i.tick(false, DT);
        }
        assertFalse(i.failed());
    }

    @Test
    void runningDryNeedsAnotherStart() {
        Ignition i = new Ignition();
        i.force(true);
        i.tick(true, DT);
        assertTrue(i.running());
        i.tick(false, DT);
        assertTrue(!i.running() && i.failed());
        i.tick(true, DT);
        assertFalse(i.running()); // abastecer nao liga sozinho
        i.turnKey(100_000);
        assertTrue(i.cranking() && !i.failed());
    }

    @Test
    void theKeyAlsoCancelsAndTurnsOff() {
        Ignition i = new Ignition();
        i.turnKey(100_000);
        i.turnKey(100_000);
        i.tick(true, 5);
        assertFalse(i.running());
        i.force(true);
        i.turnKey(100_000);
        assertTrue(!i.running() && !i.cranking());
        i.turnKey(0); // sem motor, nao ha partida
        assertTrue(i.running());
    }

    @Test
    void electricMotorsNeedNoStarter() {
        Ignition i = new Ignition();
        i.turnKey(0);
        assertTrue(i.running() && !i.cranking());
        i.tick(false, DT); // sem carga, desliga e avisa
        assertTrue(!i.running() && i.failed());
        for (EngineSize s : EngineSize.values()) {
            assertEquals(s.electric(), s.tank() == 0);
        }
        // os de imas gastam menos e arrancam mais que os de cobre
        assertTrue(EngineSize.ELECTRIC_MAGNET.fuelWatts(1) < EngineSize.ELECTRIC_COPPER.fuelWatts(1));
        assertEquals(2.0, EngineSize.ELECTRIC_MAGNET.grip() / EngineSize.ELECTRIC_COPPER.grip(), 1e-9);
    }

    @Test
    void biggerEnginesWasteMore() {
        // andando no maximo, o tanque de um motor pesado dura menos que o de um comum
        double load = 1.0;
        double coal = 80_000 * 50.0;
        double standard = EngineSize.STANDARD.tank() * coal / EngineSize.STANDARD.fuelWatts(load);
        double heavy = EngineSize.HEAVY.tank() * coal / EngineSize.HEAVY.fuelWatts(load);
        assertTrue(heavy < standard, heavy + " / " + standard);
        // o mesmo esforco custa mais num motor maior que o necessario
        assertTrue(EngineSize.HEAVY.fuelWatts(80_000 / 900_000.0) > 1.5 * EngineSize.COMPACT.fuelWatts(0.8));
        for (EngineSize s : EngineSize.values()) {
            assertTrue(s == EngineSize.REACTOR || s.fuelWatts(0) > 0 && s.fuelWatts(0) < 0.1 * s.fuelWatts(1));
        }
    }
}
