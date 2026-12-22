package com.mechanica.materials.wear;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.materials.strength.StructuralStatus;
import org.junit.jupiter.api.Test;

class WearModelTest {
    private static final double TMAX = 800.0;
    private static final WearProfile LIFE_1H = new WearProfile(3600.0);

    private static WearInputs with(double load, double speed, double temp, double lube, double quality,
                                   double wr, StructuralStatus st, double diff, double fat) {
        return new WearInputs(load, speed, temp, TMAX, lube, quality, wr, st, diff, fat);
    }

    private static WearInputs nominal() {
        return WearInputs.nominal(TMAX);
    }

    private static void near(double expected, double actual, double relTol) {
        assertTrue(Math.abs(expected - actual) <= relTol * Math.abs(expected), expected + " vs " + actual);
    }

    @Test
    void ratedConditionsConsumeExactlyTheRatedLife() {
        assertEquals(1.0 / 3600.0, WearModel.wearRatePerSecond(LIFE_1H, nominal()), 1e-15);
        WearState s = WearState.NEW_COMPONENT;
        for (int i = 0; i < 3600; i++) {
            s = WearModel.advance(s, LIFE_1H, nominal(), 1.0);
        }
        near(1.0, s.wear(), 1e-9);
        assertEquals(ComponentCondition.INOPERABLE, s.condition());
        assertEquals(3600.0, s.operatingSeconds(), 1e-6);
    }

    @Test
    void noLoadOrNoMotionMeansNoWear() {
        WearState s = WearModel.advance(WearState.NEW_COMPONENT, LIFE_1H, with(0, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0), 1000);
        assertEquals(0.0, s.wear());
        WearState stopped = WearModel.advance(WearState.NEW_COMPONENT, LIFE_1H, with(1, 0, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0), 1000);
        assertEquals(0.0, stopped.wear());
        assertEquals(0.0, stopped.operatingSeconds()); // parada nao conta como operacao
    }

    @Test
    void rateScalesLinearlyWithLoadAndSpeed() {
        double base = WearModel.wearRatePerSecond(LIFE_1H, nominal());
        near(2 * base, WearModel.wearRatePerSecond(LIFE_1H, with(2, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0)), 1e-12);
        near(3 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 3, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0)), 1e-12);
    }

    @Test
    void secondaryFactors() {
        double base = WearModel.wearRatePerSecond(LIFE_1H, nominal());
        near(5 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 0, 1, 0.5, StructuralStatus.NOMINAL, 1, 0)), 1e-12); // a seco
        near(base / 2, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 2, 0.5, StructuralStatus.NOMINAL, 1, 0)), 1e-12); // qualidade 2
        near(2 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 0.25, StructuralStatus.NOMINAL, 1, 0)), 1e-12); // material pior
        near(base / 2, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 1.0, StructuralStatus.NOMINAL, 1, 0)), 1e-12); // material melhor
        near(1.5 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 0.5, StructuralStatus.CAUTION, 1, 0)), 1e-12);
        near(3 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 0.5, StructuralStatus.CRITICAL, 1, 0)), 1e-12);
        near(1.5 * base, WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1.5, 0)), 1e-12); // dificuldade
        // piso da resistencia: material com indice 0 nao gera taxa infinita
        assertTrue(Double.isFinite(WearModel.wearRatePerSecond(LIFE_1H, with(1, 1, 293.15, 1, 1, 0.0, StructuralStatus.NOMINAL, 1, 0))));
    }

    @Test
    void temperatureFactorAnchorsAndMonotonic() {
        assertEquals(1.0, WearModel.temperatureFactor(293.15, TMAX));
        assertEquals(1.0, WearModel.temperatureFactor(400, TMAX));
        near(10.0, WearModel.temperatureFactor(800, TMAX), 1e-12);
        near(21.25, WearModel.temperatureFactor(5000, TMAX), 1e-12); // limitado
        double prev = 1.0;
        for (double t = 200; t < 1500; t += 5) {
            double f = WearModel.temperatureFactor(t, TMAX);
            assertTrue(f >= prev - 1e-12);
            prev = f;
        }
    }

    @Test
    void conditionThresholdsAreOrdered() {
        assertEquals(ComponentCondition.NEW, ComponentCondition.classify(0.0));
        assertEquals(ComponentCondition.NEW, ComponentCondition.classify(0.049));
        assertEquals(ComponentCondition.GOOD, ComponentCondition.classify(0.05));
        assertEquals(ComponentCondition.WORN, ComponentCondition.classify(0.5));
        assertEquals(ComponentCondition.CRITICAL, ComponentCondition.classify(0.85));
        assertEquals(ComponentCondition.CRITICAL, ComponentCondition.classify(0.999));
        assertEquals(ComponentCondition.INOPERABLE, ComponentCondition.classify(1.0));
        ComponentCondition prev = ComponentCondition.NEW;
        for (double w = 0; w <= 1.0; w += 0.001) {
            ComponentCondition c = ComponentCondition.classify(w);
            assertTrue(c.ordinal() >= prev.ordinal());
            prev = c;
        }
    }

    @Test
    void fatigueIsSeparateFromAbrasionAndNotRepairable() {
        WearState s = WearModel.advance(WearState.NEW_COMPONENT, LIFE_1H, with(0, 0, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0.6), 1.0);
        assertEquals(0.0, s.wear());
        assertEquals(0.6, s.fatigueDamage());
        assertEquals(0.6, s.effectiveWear());
        assertEquals(ComponentCondition.WORN, s.condition());
        WearState repaired = WearModel.repair(s, 1.0);
        assertEquals(0.6, repaired.fatigueDamage());
        WearState dead = WearModel.advance(s, LIFE_1H, with(0, 0, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0.9), 1.0);
        assertEquals(1.0, dead.fatigueDamage()); // saturado
        assertEquals(ComponentCondition.INOPERABLE, WearModel.repair(dead, 1.0).condition()); // exige substituicao
        assertEquals(ComponentCondition.NEW, WearModel.replace().condition());
    }

    @Test
    void repairReducesWearButNotBelowZero() {
        WearState worn = new WearState(0.7, 0.1, 500);
        WearState r = WearModel.repair(worn, 0.5);
        near(0.2, r.wear(), 1e-12);
        assertEquals(500.0, r.operatingSeconds());
        assertEquals(0.0, WearModel.repair(worn, 5.0).wear());
        assertThrows(IllegalArgumentException.class, () -> WearModel.repair(worn, -0.1));
    }

    @Test
    void efficiencyDegradesMonotonically() {
        assertEquals(1.0, WearModel.efficiencyMultiplier(WearState.NEW_COMPONENT));
        double prev = 1.0;
        for (double w = 0; w < 1.0; w += 0.01) {
            double e = WearModel.efficiencyMultiplier(new WearState(w, 0, 0));
            assertTrue(e <= prev && e >= 0.7);
            prev = e;
        }
        assertEquals(0.0, WearModel.efficiencyMultiplier(new WearState(1.0, 0, 0)));
    }

    @Test
    void remainingTimeEstimateIsConsistent() {
        WearState s = new WearState(0.4, 0, 0);
        double remaining = WearModel.estimateRemainingSeconds(s, LIFE_1H, nominal());
        near(0.6 * 3600.0, remaining, 1e-9);
        WearState end = WearModel.advance(s, LIFE_1H, nominal(), remaining);
        near(1.0, end.wear(), 1e-9);
        assertEquals(Double.POSITIVE_INFINITY,
                WearModel.estimateRemainingSeconds(s, LIFE_1H, with(0, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0)));
    }

    @Test
    void persistenceValidation() throws Exception {
        WearState ok = WearState.fromStored(0.3, 0.2, 100);
        assertEquals(0.3, ok.wear());
        assertThrows(DataCorruptionException.class, () -> WearState.fromStored(1.5, 0, 0));
        assertThrows(DataCorruptionException.class, () -> WearState.fromStored(0, -0.1, 0));
        assertThrows(DataCorruptionException.class, () -> WearState.fromStored(0, 0, Double.NaN));
        assertThrows(DataCorruptionException.class, () -> WearState.fromStored(Double.NaN, 0, 0));
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new WearProfile(1));
        assertThrows(IllegalArgumentException.class, () -> new WearState(-0.1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> with(-1, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> with(1, 1, 293.15, 2, 1, 0.5, StructuralStatus.NOMINAL, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> with(1, 1, 293.15, 1, 10, 0.5, StructuralStatus.NOMINAL, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> with(1, 1, 293.15, 1, 1, 0.5, null, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> with(1, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> WearModel.advance(WearState.NEW_COMPONENT, LIFE_1H, nominal(), -1));
        assertThrows(IllegalArgumentException.class, () -> with(Double.NaN, 1, 293.15, 1, 1, 0.5, StructuralStatus.NOMINAL, 1, 0));
    }
}
