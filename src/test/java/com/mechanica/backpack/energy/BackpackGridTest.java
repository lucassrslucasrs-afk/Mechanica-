package com.mechanica.backpack.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Baterias, prioridade, sobrecarga e a auxiliar. */
class BackpackGridTest {
    private static final BackpackSettings ALL_ON = new BackpackSettings(BackpackSettings.ON, 3, true, 25, false);

    @Test
    void eachGenerationStoresMoreInAboutTheSameWeight() {
        BackpackCell prev = null;
        for (BackpackCell c : List.of(BackpackCell.PRIMITIVE, BackpackCell.INDUSTRIAL, BackpackCell.ADVANCED, BackpackCell.HIGH_DENSITY, BackpackCell.QUANTUM)) {
            if (prev != null) {
                assertTrue(c.capacity() / c.massKg() > 2.0 * prev.capacity() / prev.massKg(), c.name());
                assertTrue(c.maxOutput() > prev.maxOutput());
                assertTrue(c.minGeneration() >= prev.minGeneration());
            }
            prev = c;
        }
        // a primitiva segura a lanterna media por mais de 6 horas
        assertTrue(BackpackCell.PRIMITIVE.capacity() / BackpackLoad.lanternWatts(2) > 6 * 3600);
    }

    @Test
    void chargingRespectsRateEfficiencyAndCapacity() {
        BackpackCell c = BackpackCell.INDUSTRIAL;
        assertEquals(200.0 * 10 * 0.85, c.charged(0.0, 5_000.0, 10.0), 1e-6); // so aceita 200 W
        assertEquals(c.capacity(), c.charged(c.capacity() - 1.0, 200.0, 10.0), 1e-9);
        assertEquals(0.0, c.wants(c.capacity(), 1.0), 1e-9);
    }

    @Test
    void enoughEnergyRunsEverything() {
        var pool = List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 300_000.0));
        var step = BackpackGrid.step(pool, null, BackpackGrid.demand(ALL_ON, true, true, false), ALL_ON.order(), 5.0);
        assertTrue(step.on(BackpackLoad.CONTROLLER) && step.on(BackpackLoad.LANTERN) && step.on(BackpackLoad.MAGNET));
        assertEquals(3.0 + 16.0 + 50.0, step.watts(), 1e-9);
        assertEquals(300_000.0 - 69.0 * 5.0, step.charges().get(0), 1e-6);
        assertFalse(step.overload());
    }

    @Test
    void overloadCutsTheLowestPriority() {
        // a primitiva so fornece 120 W; pedimos 3 + 16 + 50 = 69 W: cabe. Com duas magnetizadoras imaginarias nao caberia,
        // entao testamos com um limite menor: uma celula primitiva quase sem carga nao paga os 5 s do magnetizador
        var weak = List.of(new BackpackGrid.Cell(BackpackCell.PRIMITIVE, 100.0));
        var step = BackpackGrid.step(weak, null, BackpackGrid.demand(ALL_ON, true, true, false), ALL_ON.order(), 5.0);
        assertTrue(step.on(BackpackLoad.CONTROLLER) && step.on(BackpackLoad.LANTERN));
        assertFalse(step.on(BackpackLoad.MAGNET), "o ultimo na prioridade sai primeiro");
        var magnetFirst = ALL_ON.swapPriority();
        var other = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.PRIMITIVE, 300.0)), null, BackpackGrid.demand(magnetFirst, true, true, false), magnetFirst.order(), 5.0);
        assertTrue(other.on(BackpackLoad.MAGNET) && !other.on(BackpackLoad.LANTERN), "com a prioridade trocada, a lanterna sai");
    }

    @Test
    void powerLimitIsAnOverload() {
        var demand = Map.of(BackpackLoad.CONTROLLER, 3.0, BackpackLoad.MAGNET, 500.0);
        var step = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 600_000.0)), null, demand,
                List.of(BackpackLoad.CONTROLLER, BackpackLoad.MAGNET), 1.0);
        assertFalse(step.on(BackpackLoad.MAGNET));
        assertTrue(step.overload(), "pedir mais que 400 W e sobrecarga");
    }

    @Test
    void emptyMeansEverythingOffButTheInventoryDoesNotCare() {
        var step = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.PRIMITIVE, 0.0)), null, BackpackGrid.demand(ALL_ON, true, true, true), ALL_ON.order(), 5.0);
        assertEquals(0, step.onMask());
        assertFalse(step.overload());
        var none = BackpackGrid.step(List.of(), null, BackpackGrid.demand(ALL_ON, true, true, true), ALL_ON.order(), 5.0);
        assertEquals(0, none.onMask());
    }

    @Test
    void cellsShareTheLoadByCharge() {
        var pool = List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 300_000.0), new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 100_000.0));
        var step = BackpackGrid.step(pool, null, Map.of(BackpackLoad.CONTROLLER, 3.0, BackpackLoad.LANTERN, 16.0), ALL_ON.order(), 100.0);
        double a = 300_000.0 - step.charges().get(0);
        double b = 100_000.0 - step.charges().get(1);
        assertEquals(1900.0, a + b, 1e-6);
        assertEquals(3.0, a / b, 1e-6);
    }

    @Test
    void auxiliaryIsAReserveAndRefillsFromTheRest() {
        var aux = new BackpackGrid.Cell(BackpackCell.AUXILIARY, 200_000.0);
        // com as normais vazias, a auxiliar paga
        var dry = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 0.0)), aux, Map.of(BackpackLoad.CONTROLLER, 3.0, BackpackLoad.LANTERN, 8.0), ALL_ON.order(), 10.0);
        assertTrue(dry.on(BackpackLoad.LANTERN));
        assertEquals(200_000.0 - 110.0, dry.auxCharge(), 1e-6);
        // com as normais cheias, a auxiliar nao gasta e ainda recarrega ate 150 W com 95%
        var full = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 600_000.0)), aux, Map.of(BackpackLoad.CONTROLLER, 3.0), ALL_ON.order(), 10.0);
        assertEquals(200_000.0 + 150.0 * 10 * 0.95, full.auxCharge(), 1e-6);
        assertEquals(600_000.0 - 30.0 - 1500.0, full.charges().get(0), 1e-6);
        // abaixo da metade, nao tira das normais
        var half = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.INDUSTRIAL, 250_000.0)), aux, Map.of(BackpackLoad.CONTROLLER, 3.0), ALL_ON.order(), 10.0);
        assertEquals(200_000.0, half.auxCharge(), 1e-6);
    }

    @Test
    void settingsCycleAndClamp() {
        BackpackSettings s = BackpackSettings.DEFAULT;
        assertEquals(BackpackSettings.OFF, s.nextLantern().lantern());
        assertEquals(3, s.nextLevel().lanternLevel());
        assertEquals(1, s.nextLevel().nextLevel().lanternLevel());
        assertEquals(25, s.radius(10).magnetRadius());
        assertEquals(1, s.radius(-100).magnetRadius());
        assertEquals(50.0, BackpackLoad.magnetWatts(25), 1e-9);
    }

    @Test
    void aZeroLengthStepChangesNothing() {
        var aux = new BackpackGrid.Cell(BackpackCell.AUXILIARY, 300_000.0);
        var step = BackpackGrid.step(List.of(new BackpackGrid.Cell(BackpackCell.ADVANCED, 960_000.0)), aux, Map.of(BackpackLoad.CONTROLLER, 3.0), ALL_ON.order(), 0.0);
        assertEquals(300_000.0, step.auxCharge(), 1e-9); // o primeiro passo depois de vestir tem dt zero
        assertEquals(960_000.0, step.charges().get(0), 1e-9);
        assertEquals(0.0, new BackpackGrid.Cell(BackpackCell.AUXILIARY, Double.NaN).charge(), 0.0);
    }
}
