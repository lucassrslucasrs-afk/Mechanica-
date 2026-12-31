package com.mechanica.industrial.panel;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.structures.selection.GridPos;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Desgaste por peca: carga, calor, troca individual, manutencao e perda de forca. */
class PartWearTest {
    private static final GridPos A = new GridPos(1, 0, 0);
    private static final GridPos B = new GridPos(2, 0, 0);

    @Test
    void wearFollowsLoadAndHeat() {
        assertEquals(PartWear.BASE_RATE, PartWear.rate(1.0, 0.5), 1e-15);
        assertEquals(0.2 * PartWear.BASE_RATE, PartWear.rate(0.0, 0.5), 1e-15);
        assertEquals(4.0 * PartWear.BASE_RATE, PartWear.rate(1.0, 1.0), 1e-15);
        for (int x = -50; x < 50; x++) {
            double s = PartWear.spread(new GridPos(x, x * 3, -x));
            assertTrue(s >= 0.8 && s <= 1.2, "" + s);
        }
    }

    @Test
    void partsFailOneByOneAndCanBeReplaced() {
        PartWear w = new PartWear();
        w.track(Set.of(A, B));
        w.work(false, 1.0, 0.5, 1e9);
        assertEquals(0.0, w.worst());
        w.work(true, 1.0, 0.5, 20 * 3600.0 * 0.7);
        assertTrue(w.worst() > 0.55 && w.worst() < 0.85, "" + w.worst());
        assertTrue(w.factor() < 1.0 && w.factor() > 0.8);
        while (!w.damaged()) {
            w.work(true, 1.0, 0.5, 60.0);
        }
        assertEquals(0.0, w.factor());
        GridPos broken = w.ranking(1).get(0).getKey();
        GridPos other = broken.equals(A) ? B : A;
        w.track(Set.of(other)); // quebrou a gasta
        w.track(Set.of(A, B)); // pos uma nova
        assertEquals(0.0, (double) w.snapshot().get(broken));
        assertTrue(w.snapshot().get(other) > 0.5);
        assertFalse(w.damaged());
        w.service();
        assertEquals(0.0, w.worst());
        assertEquals(1.0, w.factor());
    }
}
