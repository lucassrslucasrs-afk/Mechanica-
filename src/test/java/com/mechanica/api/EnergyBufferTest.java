package com.mechanica.api;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.energy.EnergyBuffer;
import com.mechanica.api.energy.EnergyType;
import org.junit.jupiter.api.Test;

class EnergyBufferTest {
    private static final EnergyType E = new EnergyType("energy.test");

    private static EnergyBuffer buf(double cap, double init) {
        return new EnergyBuffer(E, cap, init, 100.0, 200.0);
    }

    @Test
    void simulateDoesNotChangeState() {
        EnergyBuffer b = buf(1000, 500);
        assertEquals(300.0, b.extractEnergy(300, true));
        assertEquals(400.0, b.insertEnergy(400, true));
        assertEquals(500.0, b.storedJoules());
    }

    @Test
    void clampsToCapacityAndStored() {
        EnergyBuffer b = buf(1000, 900);
        assertEquals(100.0, b.insertEnergy(500, false));
        assertEquals(1000.0, b.storedJoules());
        assertEquals(1000.0, b.extractEnergy(5000, false));
        assertEquals(0.0, b.storedJoules());
        assertEquals(0.0, b.extractEnergy(1, false));
    }

    @Test
    void conservesEnergyOverManyOperations() {
        EnergyBuffer b = buf(1000, 0);
        double in = 0, out = 0;
        for (int i = 0; i < 1000; i++) {
            in += b.insertEnergy(7.5 + (i % 13), false);
            out += b.extractEnergy(5.0 + (i % 11), false);
        }
        assertTrue(Math.abs((in - out) - b.storedJoules()) < 1e-6);
        assertTrue(b.storedJoules() >= 0 && b.storedJoules() <= b.capacityJoules());
    }

    @Test
    void demandIsZeroWhenFull() {
        EnergyBuffer b = buf(100, 100);
        assertEquals(0.0, b.demandPowerWatts());
        b.extractEnergy(1, false);
        assertEquals(100.0, b.demandPowerWatts());
    }

    @Test
    void rejectsInvalidArguments() {
        EnergyBuffer b = buf(100, 0);
        assertThrows(IllegalArgumentException.class, () -> b.insertEnergy(-1, false));
        assertThrows(IllegalArgumentException.class, () -> b.extractEnergy(Double.NaN, false));
        assertThrows(IllegalArgumentException.class, () -> buf(100, 101));
        assertThrows(IllegalArgumentException.class, () -> new EnergyBuffer(null, 1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new EnergyBuffer(E, -1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new EnergyType(" "));
    }
}
