package com.mechanica.industrial.turbine;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.industrial.combustion.CapacityClass;
import com.mechanica.industrial.turbine.TurbineLayout.Problem;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Turbinas e maquina a vapor montadas: tipo, estagios, potencia e regras. */
class TurbineLayoutTest {
    private static final GridPos C = new GridPos(0, 0, 0);

    /** Rotor em x de 1 a n com pas em cima e embaixo, carcacas e a alimentacao dada. */
    private static Map<GridPos, TurbinePart> turbine(int n, TurbinePart feed) {
        Map<GridPos, TurbinePart> m = new HashMap<>();
        for (int x = 1; x <= n; x++) {
            m.put(new GridPos(x, 0, 0), TurbinePart.ROTOR);
            m.put(new GridPos(x, 1, 0), TurbinePart.BLADES);
            m.put(new GridPos(x, -1, 0), TurbinePart.BLADES);
        }
        for (int x = 1; x <= n; x += 2) {
            m.put(new GridPos(x, 2, 0), TurbinePart.CASING);
        }
        m.put(new GridPos(1, 0, 1), feed);
        m.put(new GridPos(2, 0, 1), TurbinePart.REGULATOR);
        return m;
    }

    private static TurbineLayout check(Map<GridPos, TurbinePart> m) {
        return TurbineLayout.check(C, m, 0);
    }

    private static boolean has(TurbineLayout l, Problem.Kind kind, TurbinePart part) {
        return l.problems().stream().anyMatch(p -> p.kind() == kind && p.part() == part);
    }

    @Test
    void steamTurbineGetsBetterWithStages() {
        TurbineLayout one = check(turbine(1, TurbinePart.STEAM_INLET));
        TurbineLayout four = check(turbine(4, TurbinePart.STEAM_INLET));
        assertTrue(four.valid(), four.problems().toString());
        assertEquals(TurbineKind.STEAM_TURBINE, four.kind());
        assertEquals(Face.EAST, four.coupling());
        assertEquals(8, four.working());
        assertEquals(4, four.stages());
        assertEquals(0.62, TurbinePerformance.efficiency(one), 1e-9);
        assertEquals(0.80, TurbinePerformance.efficiency(four), 1e-9);
        assertEquals(0.40, TurbinePerformance.steamFlow(four), 1e-9);
        double ideal = 0.40 * TurbinePerformance.steamDrop();
        assertEquals(ideal, TurbinePerformance.inputWatts(four, 0), 1e-6 * ideal);
        assertEquals(ideal * 0.80, TurbinePerformance.shaftWatts(four, 0), 1e-6 * ideal);
        assertEquals(TurbinePerformance.steamSpec(four, 1).flowCoefficient() / 2, TurbinePerformance.steamSpec(four, 2).flowCoefficient(), 1e-12);
    }

    @Test
    void steamEngineUsesPistonsDistributorsAndChambers() {
        Map<GridPos, TurbinePart> m = new HashMap<>();
        for (int x = 1; x <= 2; x++) {
            m.put(new GridPos(x, 0, 0), TurbinePart.ROTOR);
            m.put(new GridPos(x, 1, 0), TurbinePart.PISTON);
            m.put(new GridPos(x, 0, -1), TurbinePart.PISTON);
        }
        m.put(new GridPos(1, 2, 0), TurbinePart.DISTRIBUTOR);
        m.put(new GridPos(1, 0, 1), TurbinePart.STEAM_INLET);
        m.put(new GridPos(2, 0, 1), TurbinePart.REGULATOR);
        TurbineLayout l = check(m);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(TurbineKind.STEAM_ENGINE, l.kind());
        assertEquals(0.55, TurbinePerformance.efficiency(l), 1e-9);
        m.put(new GridPos(2, 2, 0), TurbinePart.EXPANSION_CHAMBER);
        assertEquals(0.65, TurbinePerformance.efficiency(check(m)), 1e-9);
        m.put(new GridPos(1, -1, 0), TurbinePart.PISTON); // terceiro no primeiro bloco: nao vale
        assertTrue(has(check(m), Problem.Kind.LOOSE_WORKING, TurbinePart.PISTON));
        m.remove(new GridPos(1, -1, 0));
        m.remove(new GridPos(2, 0, 1));
        assertTrue(has(check(m), Problem.Kind.MISSING, TurbinePart.REGULATOR));
    }

    @Test
    void hydraulicPowerComesFromTheHead() {
        Map<GridPos, TurbinePart> m = turbine(2, TurbinePart.WATER_INTAKE);
        m.remove(new GridPos(2, 0, 1)); // agua nao precisa de regulador de pressao
        TurbineLayout l = check(m);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(TurbineKind.HYDRAULIC, l.kind());
        assertEquals(1000 * 9.81 * 10 * 0.2, TurbinePerformance.waterWatts(l, 10), 1e-6);
        assertEquals(TurbinePerformance.waterWatts(l, 32), TurbinePerformance.waterWatts(l, 100), 1e-9);
        assertEquals(1000 * 9.81 * 10 * 0.2 * 0.79, TurbinePerformance.shaftWatts(l, 10), 1e-6);
        assertEquals(0.0, TurbinePerformance.shaftWatts(l, 0));
    }

    @Test
    void gasTurbineNeedsCooling() {
        Map<GridPos, TurbinePart> m = turbine(3, TurbinePart.COMBUSTOR);
        TurbineLayout l = check(m);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(TurbineKind.GAS, l.kind());
        assertEquals(0.32, TurbinePerformance.efficiency(l), 1e-9);
        assertEquals(72_000.0 / 0.32, TurbinePerformance.gasInputWatts(l), 1e-6);
        int short_ = TurbinePerformance.coolingShort(l);
        assertTrue(short_ > 0);
        assertTrue(TurbinePerformance.coolingLimit(l) < 1.0);
        for (int i = 0; i < short_; i++) {
            m.put(new GridPos(1 + i, 0, -1), TurbinePart.COOLING);
        }
        TurbineLayout cooled = check(m);
        assertEquals(0, TurbinePerformance.coolingShort(cooled));
        assertEquals(1.0, TurbinePerformance.coolingLimit(cooled));
        assertEquals(72_000.0, TurbinePerformance.shaftWatts(cooled, 0), 1e-6);
        assertEquals(72_000.0 / 0.32 / 46e6, TurbinePerformance.fuelKgPerSecond(cooled, 46e6), 1e-12);
    }

    @Test
    void wrongMixesAreRefused() {
        Map<GridPos, TurbinePart> twoFeeds = turbine(2, TurbinePart.STEAM_INLET);
        twoFeeds.put(new GridPos(2, 0, -1), TurbinePart.COMBUSTOR);
        assertTrue(check(twoFeeds).problems().stream().anyMatch(p -> p.kind() == Problem.Kind.MIXED));
        Map<GridPos, TurbinePart> waterPistons = new HashMap<>(Map.of(new GridPos(1, 0, 0), TurbinePart.ROTOR, new GridPos(1, 1, 0), TurbinePart.PISTON,
                new GridPos(1, 2, 0), TurbinePart.DISTRIBUTOR, new GridPos(1, 0, 1), TurbinePart.WATER_INTAKE));
        assertTrue(has(check(waterPistons), Problem.Kind.WRONG_FEED, TurbinePart.WATER_INTAKE));
        Map<GridPos, TurbinePart> noFeed = turbine(2, TurbinePart.CASING);
        assertTrue(check(noFeed).problems().stream().anyMatch(p -> p.kind() == Problem.Kind.NO_FEED));
        Map<GridPos, TurbinePart> noCasing = turbine(2, TurbinePart.STEAM_INLET);
        noCasing.remove(new GridPos(1, 2, 0));
        assertTrue(has(check(noCasing), Problem.Kind.MISSING, TurbinePart.CASING));
        Map<GridPos, TurbinePart> bent = turbine(2, TurbinePart.STEAM_INLET);
        bent.put(new GridPos(2, 0, -1), TurbinePart.ROTOR);
        assertTrue(has(check(bent), Problem.Kind.ROTOR_NOT_STRAIGHT, TurbinePart.ROTOR));
    }

    @Test
    void governorAndTrip() {
        double w = TurbinePerformance.ratedOmega();
        assertEquals(1.0, TurbinePerformance.governor(w));
        assertEquals(0.0, TurbinePerformance.governor(w * 300 / 240), 1e-9);
        assertFalse(TurbinePerformance.overspeed(w));
        assertTrue(TurbinePerformance.overspeed(w * 430 / 240));
        TurbineLayout l = check(turbine(1, TurbinePart.STEAM_INLET));
        assertEquals(3000.0, TurbinePerformance.rotorRpm(l, w), 1e-9);
    }

    @Test
    void scanAndCapacity() {
        Map<GridPos, TurbinePart> m = turbine(3, TurbinePart.STEAM_INLET);
        Optional<TurbineLayout> l = TurbineLayout.scan(C, p -> m.containsKey(p) ? Optional.of(Optional.of(m.get(p))) : Optional.empty());
        assertTrue(l.get().valid());
        assertEquals(m.size(), l.get().blocks().size());
        assertTrue(TurbineLayout.scan(C, p -> p.x() == 3 ? null : m.containsKey(p) ? Optional.of(Optional.of(m.get(p))) : Optional.empty()).isEmpty());
        Optional<TurbineLayout> other = TurbineLayout.scan(C, p -> p.equals(new GridPos(4, 0, 0)) ? Optional.of(Optional.empty())
                : m.containsKey(p) ? Optional.of(Optional.of(m.get(p))) : Optional.empty());
        assertTrue(other.get().problems().stream().anyMatch(p -> p.kind() == Problem.Kind.SECOND_CONTROLLER));
        assertNotNull(TurbinePerformance.capacity(l.get(), 0));
        assertEquals(CapacityClass.M1, TurbinePerformance.capacity(check(turbine(1, TurbinePart.STEAM_INLET)), 0));
    }
}
