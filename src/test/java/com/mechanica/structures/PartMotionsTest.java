package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.structures.sync.PartMotions;
import org.junit.jupiter.api.Test;

class PartMotionsTest {
    @Test
    void spinningPartsKeepTurningAndFlapsSettle() {
        PartMotions m = new PartMotions(new boolean[] {true, false});
        m.receive(new float[] {10f, 0.3f});
        for (int i = 0; i < 40; i++) {
            m.tick();
        }
        assertEquals(20.0, m.angle(0, 1.0), 1e-6);
        assertEquals(19.75, m.angle(0, 0.5), 1e-6);
        assertEquals(0.3, m.angle(1, 1.0), 1e-3);
        assertEquals(0.0, m.angle(-1, 1.0));
        m.receive(new float[] {0f, Float.NaN});
        m.receive(new float[] {5f}); // de outra estrutura: ignorada
        m.tick();
        m.tick();
        assertEquals(20.0, m.angle(0, 1.0), 1e-6);
        assertTrue(m.angle(1, 1.0) < 0.3);
    }
}
