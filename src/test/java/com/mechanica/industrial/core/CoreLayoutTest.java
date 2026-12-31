package com.mechanica.industrial.core;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.core.CoreLayout.Problem;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Nucleos energeticos montados: tipos, regras, potencia, refrigeracao e instabilidade. */
class CoreLayoutTest {
    /** n nucleos em fila em x de 1 a n, camara em cima de cada um, mais as pecas dadas em y = -1. */
    private static Map<GridPos, CorePart> core(CorePart kind, int n, CorePart... extras) {
        Map<GridPos, CorePart> m = new HashMap<>();
        for (int x = 1; x <= n; x++) {
            m.put(new GridPos(x, 0, 0), kind);
            m.put(new GridPos(x, 1, 0), CorePart.CHAMBER);
        }
        for (int i = 0; i < extras.length; i++) {
            m.put(new GridPos(1 + i, -1, 0), extras[i]);
        }
        return m;
    }

    private static boolean has(CoreLayout l, Problem.Kind kind, CorePart part) {
        return l.problems().stream().anyMatch(p -> p.kind() == kind && p.part() == part);
    }

    @Test
    void hydrogenCellNeedsFeedAndConverter() {
        CoreLayout l = CoreLayout.check(core(CorePart.HYDROGEN_CORE, 2, CorePart.CONVERTER, CorePart.FEED, CorePart.COOLING), 0);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(CoreKind.HYDROGEN, l.kind());
        assertEquals(2, l.cores());
        assertEquals(72_000.0 * 0.55, CorePerformance.outputWatts(l), 1e-6);
        assertFalse(l.electric());
        assertEquals(60e6 / 72_000.0, CorePerformance.secondsPerItem(l), 1e-9);
        CoreLayout noFeed = CoreLayout.check(core(CorePart.HYDROGEN_CORE, 2, CorePart.CONVERTER), 0);
        assertTrue(has(noFeed, Problem.Kind.MISSING, CorePart.FEED));
    }

    @Test
    void fluxNeedsSafetyAndEnoughConverters() {
        CoreLayout l = CoreLayout.check(core(CorePart.FLUX_CORE, 3, CorePart.CONVERTER, CorePart.CONVERTER), 0);
        assertTrue(has(l, Problem.Kind.MISSING, CorePart.CONVERTER)); // 240 kW pedem 3
        assertTrue(has(l, Problem.Kind.MISSING, CorePart.SAFETY));
        CoreLayout ok = CoreLayout.check(core(CorePart.FLUX_CORE, 3, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.SAFETY, CorePart.COOLING), 0);
        assertTrue(ok.valid(), ok.problems().toString());
        assertEquals(240_000.0, CorePerformance.outputWatts(ok), 1e-6);
        assertEquals(3.0, CorePerformance.stabilizersNeeded(ok));
    }

    @Test
    void coolingLimitsPower() {
        CoreLayout hot = CoreLayout.check(core(CorePart.AETHER_CORE, 1, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.SAFETY), 0);
        assertTrue(hot.valid(), hot.problems().toString());
        assertEquals(195_000.0, CorePerformance.heatWatts(hot), 1e-6);
        assertEquals(4, CorePerformance.coolingShort(hot));
        assertEquals(0.0, CorePerformance.outputWatts(hot)); // sem refrigeracao nao roda
        CoreLayout cool = CoreLayout.check(core(CorePart.AETHER_CORE, 1, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.SAFETY,
                CorePart.COOLING, CorePart.COOLING, CorePart.COOLING, CorePart.COOLING), 0);
        assertEquals(0, CorePerformance.coolingShort(cool));
        assertEquals(105_000.0, CorePerformance.outputWatts(cool), 1e-6);
        CoreLayout half = CoreLayout.check(core(CorePart.AETHER_CORE, 1, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.SAFETY, CorePart.COOLING, CorePart.COOLING), 0);
        assertEquals(120.0 / 195.0, CorePerformance.coolingLimit(half), 1e-9);
    }

    @Test
    void wrongShapes() {
        Map<GridPos, CorePart> mixed = core(CorePart.FLUX_CORE, 1, CorePart.CONVERTER, CorePart.SAFETY);
        mixed.put(new GridPos(1, 2, 0), CorePart.HYDROGEN_CORE);
        assertTrue(CoreLayout.check(mixed, 0).problems().stream().anyMatch(p -> p.kind() == Problem.Kind.MIXED_CORES));
        Map<GridPos, CorePart> loose = core(CorePart.HYDROGEN_CORE, 1, CorePart.CONVERTER, CorePart.FEED);
        loose.put(new GridPos(0, 0, 3), CorePart.HYDROGEN_CORE);
        assertTrue(has(CoreLayout.check(loose, 0), Problem.Kind.LOOSE_CORE, CorePart.CHAMBER));
        assertTrue(CoreLayout.check(Map.of(new GridPos(1, 0, 0), CorePart.CHAMBER), 0).problems().stream().anyMatch(p -> p.kind() == Problem.Kind.NO_CORE));
        Map<GridPos, CorePart> m = core(CorePart.HYDROGEN_CORE, 1, CorePart.CONVERTER, CorePart.FEED);
        assertTrue(CoreLayout.scan(new GridPos(0, 0, 0), p -> p.x() == 1 && p.y() == 1 ? null : m.containsKey(p) ? Optional.of(Optional.of(m.get(p))) : Optional.empty()).isEmpty());
        assertTrue(CoreLayout.scan(new GridPos(0, 0, 0), p -> m.containsKey(p) ? Optional.of(Optional.of(m.get(p))) : Optional.empty()).get().valid());
    }

    @Test
    void instabilityScramsWithoutStabilizers() {
        Map<GridPos, CorePart> m = core(CorePart.FLUX_CORE, 2, CorePart.CONVERTER, CorePart.CONVERTER, CorePart.SAFETY, CorePart.COOLING);
        CoreLayout bare = CoreLayout.check(m, 0);
        CoreDrive drive = new CoreDrive();
        double t = 0.0;
        while (!drive.scrammed() && t < 60.0) {
            drive.update(bare, true, 1.0, 0.05);
            t += 0.05;
        }
        assertTrue(drive.scrammed());
        assertEquals(1.0 / (2 * CoreDrive.RISE_PER_MISSING), t, 0.1); // faltam 2: 12,5 s
        assertEquals(CoreDrive.SCRAM_SECONDS, drive.scramLeft(), 0.06);
        m.put(new GridPos(1, 0, 1), CorePart.STABILIZER);
        m.put(new GridPos(2, 0, 1), CorePart.STABILIZER);
        CoreLayout stable = CoreLayout.check(m, 0);
        CoreDrive calm = new CoreDrive();
        for (int i = 0; i < 2000; i++) {
            calm.update(stable, true, 1.0, 0.05);
        }
        assertEquals(0.0, calm.instability());
        CoreDrive low = new CoreDrive();
        low.update(bare, true, 0.0, 1.0); // no nivel zero nao sobe
        assertEquals(0.0, low.instability());
        CoreDrive water = new CoreDrive();
        water.update(CoreLayout.check(core(CorePart.HYDROGEN_CORE, 1, CorePart.CONVERTER, CorePart.FEED), 0), true, 1.0, 100.0);
        assertFalse(water.scrammed());
    }
}
