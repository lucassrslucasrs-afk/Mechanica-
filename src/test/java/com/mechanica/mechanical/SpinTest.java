package com.mechanica.mechanical;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpinTest {
    @Test
    void followsTheRotationBetweenAnnouncements() {
        Spin s = new Spin(1.0, 100, 10.0);
        assertEquals(1.0, s.angleAt(100), 1.0e-12);
        assertEquals(11.0, s.angleAt(120), 1.0e-12);
        assertEquals(1.25, s.angleAt(100.5), 1.0e-12);
    }

    /** Maquina parada nao se mexe, nem com um resto de rotacao. */
    @Test
    void stoppedMeansStill() {
        Spin s = new Spin(2.0, 0, 5.0).withRate(1.0e-4, 20);
        assertEquals(0.0, s.omega());
        assertEquals(s.angleAt(20), s.angleAt(9000));
    }

    @Test
    void changingTheRateNeverJumps() {
        Spin s = new Spin(0.3, 7, 42.0);
        assertEquals(s.angleAt(31), s.withRate(-9.0, 31).angleAt(31), 1.0e-9);
    }

    /** So avisa quando a diferenca aparece; ligar e parar sempre avisa. */
    @Test
    void announcesOnlyVisibleChanges() {
        Spin s = new Spin(0.0, 0, 100.0);
        assertFalse(s.differsFrom(100.0));
        assertFalse(s.differsFrom(97.0));
        assertTrue(s.differsFrom(90.0));
        assertTrue(s.differsFrom(-100.0));
        assertTrue(s.differsFrom(0.0));
        assertTrue(Spin.REST.differsFrom(0.02));
        assertFalse(Spin.REST.differsFrom(0.0));
        assertFalse(Spin.REST.differsFrom(Double.NaN));
    }
}
