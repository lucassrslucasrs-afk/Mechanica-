package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.structures.selection.GridPos;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EngineHealthTest {
    private static final double AMBIENT = 293.15;
    private static final double SMALL = 2_200.0;
    private static final double LARGE = 6_500.0;

    /** Trabalha no que consegue dar, como um veiculo com o pedal no fundo. */
    private static EngineHealth flatOut(EngineSize size, double radiators, double minutes) {
        EngineHealth h = new EngineHealth(size, AMBIENT, 0.0);
        for (int i = 0; i < minutes * 60 * 20; i++) {
            h.step(h.power(), radiators, AMBIENT, 0.05);
        }
        return h;
    }

    @Test
    void enoughRadiatorsKeepFullPower() {
        for (EngineHealth h : new EngineHealth[] {flatOut(EngineSize.ASSEMBLED, 0.0, 15), flatOut(EngineSize.V_BLOCK, 2 * SMALL, 15), flatOut(EngineSize.INDUSTRIAL, 2 * LARGE, 15)}) {
            assertFalse(h.hot(), h.kelvin() + " K");
            assertTrue(h.power() > 0.97 && h.wear() < 0.1, h.power() + ", " + h.wear());
        }
    }

    @Test
    void withoutRadiatorsBigEnginesProtectThemselves() {
        for (EngineSize size : new EngineSize[] {EngineSize.V_BLOCK, EngineSize.INDUSTRIAL}) {
            EngineHealth h = flatOut(size, 0.0, 5);
            assertTrue(h.hot() && h.power() < 0.5 && h.power() > 0.2, size + ": " + h.power());
            assertTrue(h.kelvin() < 450.0, h.kelvin() + " K");
        }
        // um radiador so ajuda, mas nao basta
        EngineHealth one = flatOut(EngineSize.V_BLOCK, SMALL, 5);
        assertTrue(one.hot() && one.power() > 0.7 && one.power() < 0.95, "" + one.power());
        // andando leve, nem precisa
        EngineHealth easy = new EngineHealth(EngineSize.V_BLOCK, AMBIENT, 0.0);
        easy.step(0.2, 0.0, AMBIENT, 3600);
        assertFalse(easy.hot());
    }

    @Test
    void heatWearsThePistonsAndRepairFixesThem() {
        EngineHealth cool = flatOut(EngineSize.INDUSTRIAL, 2 * LARGE, 10);
        EngineHealth hot = flatOut(EngineSize.INDUSTRIAL, 0.0, 10);
        assertTrue(hot.wear() > 10 * cool.wear(), hot.wear() + " / " + cool.wear());
        EngineHealth worn = new EngineHealth(EngineSize.INDUSTRIAL, AMBIENT, 1.0);
        assertEquals(0.7, worn.power(), 1e-9);
        assertEquals(1.4, worn.fuelWatts(0.5) / EngineSize.INDUSTRIAL.fuelWatts(0.5), 1e-9);
        worn.repair();
        assertEquals(1.0, worn.power(), 1e-9);
    }

    @Test
    void readyMadeEnginesNeedNoCare() {
        EngineHealth h = new EngineHealth(EngineSize.HEAVY, AMBIENT, 0.0);
        h.step(1.0, 0.0, AMBIENT, 1e5);
        assertEquals(AMBIENT, h.kelvin());
        assertEquals(1.0, h.power());
        assertThrows(IllegalArgumentException.class, () -> new EngineHealth(EngineSize.V_BLOCK, Double.NaN, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new EngineHealth(EngineSize.V_BLOCK, 300.0, 1.5));
    }

    @Test
    void enginesCoolDownWhenOff() {
        EngineHealth h = flatOut(EngineSize.V_BLOCK, 2 * SMALL, 5);
        double wear = h.wear();
        h.step(-1.0, 2 * SMALL, AMBIENT, 600);
        assertEquals(AMBIENT, h.kelvin(), 1.0);
        assertEquals(wear, h.wear());
    }

    @Test
    void radiatorsInARowAreShared() {
        GridPos v = new GridPos(0, 0, 0);
        GridPos big = new GridPos(3, 0, 0);
        GridPos alone = new GridPos(0, 5, 0);
        GridPos ready = new GridPos(1, 1, 0);
        Map<GridPos, EngineSize> engines = Map.of(v, EngineSize.V_BLOCK, big, EngineSize.INDUSTRIAL, alone, EngineSize.V_BLOCK, ready, EngineSize.HEAVY);
        // dois em fila entre os motores, e um solto longe de tudo
        Map<GridPos, Double> got = EngineCooling.share(engines, Map.of(new GridPos(1, 0, 0), 2_200.0, new GridPos(2, 0, 0), 2_200.0, new GridPos(9, 9, 9), 6_500.0));
        assertEquals(4_400.0, got.get(v) + got.get(big), 1e-6);
        assertEquals(EngineSize.V_BLOCK.heatWatts(1) / EngineSize.INDUSTRIAL.heatWatts(1), got.get(v) / got.get(big), 1e-9);
        assertEquals(0.0, got.get(alone), 0.0);
        assertEquals(0.0, got.get(ready), 0.0);
    }
}
