package com.mechanica.config;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.units.Temperature;
import org.junit.jupiter.api.Test;

class ServerSettingsTest {
    private static ServerSettings with(double k, int budget, int nodes) {
        return new ServerSettings(k, SimulationDifficulty.STANDARD, budget, nodes);
    }

    @Test
    void defaultsAreValidAndPhysical() {
        ServerSettings d = ServerSettings.defaults();
        assertTrue(d.ambientTemperatureKelvin() > 0.0);
        assertEquals(SimulationDifficulty.STANDARD, d.difficulty());
        assertTrue(Math.abs(d.ambientTemperatureKelvin() - 293.15) < 1e-9);
    }

    @Test
    void rangesNeverReachAbsoluteZero() {
        assertTrue(ConfigLimits.AMBIENT_TEMPERATURE_CELSIUS.min() > Temperature.ABSOLUTE_ZERO_CELSIUS);
    }

    @Test
    void rejectsImpossibleValues() {
        assertThrows(IllegalArgumentException.class, () -> with(0.0, 10, 4096));
        assertThrows(IllegalArgumentException.class, () -> with(-5.0, 10, 4096));
        assertThrows(IllegalArgumentException.class, () -> with(Double.NaN, 10, 4096));
        assertThrows(IllegalArgumentException.class, () -> with(293.15, 0, 4096));
        assertThrows(IllegalArgumentException.class, () -> with(293.15, 10, 1));
        assertThrows(IllegalArgumentException.class, () -> new ServerSettings(293.15, null, 10, 4096));
    }

    @Test
    void invalidRangeDefinitionRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ConfigLimits.IntRange(5, 1, 10));
        assertThrows(IllegalArgumentException.class, () -> new ConfigLimits.DoubleRange(0.0, 2.0, 1.0));
    }

    @Test
    void difficultyNeverCreatesEnergy() {
        for (SimulationDifficulty d : SimulationDifficulty.values()) {
            assertTrue(d.lossMultiplier() > 0.0);
            assertTrue(d.wearMultiplier() > 0.0);
        }
    }
}
