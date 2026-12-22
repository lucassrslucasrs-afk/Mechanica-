package com.mechanica.thermal.combustion;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.thermal.transfer.ConvectionMode;
import com.mechanica.thermal.transfer.SurfaceExchange;
import com.mechanica.thermal.transfer.SurfaceFinish;
import com.mechanica.thermal.transfer.ThermalNetwork;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CombustionTest {
    private static final double AIR = 300.0;
    private static final double CAPACITY = 1.0e6;
    private static final FuelSpec COAL = FuelSpec.ofBurnTicks(FuelKind.COAL, 1600);
    /** 50 kW, ar ate o dobro do necessario, contato de 40 W/K, corte a 1200 K. */
    private static final FireboxSpec SPEC = FireboxSpec.withAirRatio(50_000, 2.0, 40, 1200);
    /** Abertura que da 20 % de sobra de ar com alimentacao total. */
    private static final FireboxControl GOOD = new FireboxControl(1.0, 0.6);

    private static final class Pile implements FuelSupply {
        final ArrayDeque<FuelSpec> items = new ArrayDeque<>();

        Pile add(FuelSpec f, int count) {
            for (int i = 0; i < count; i++) {
                items.add(f);
            }
            return this;
        }

        @Override
        public Optional<FuelSpec> peek() {
            return Optional.ofNullable(items.peek());
        }

        @Override
        public void take() {
            items.remove();
        }
    }

    private static Firebox firebox(FireboxSpec spec) {
        return new Firebox(spec, FireboxState.EMPTY);
    }

    private static void assertBalance(CombustionStep s) {
        assertEquals(s.fuelJoules(), s.deliveredJoules() + s.flueJoules() + s.unburntJoules(), 1e-9 * (1 + s.fuelJoules()));
    }

    @Test
    void vanillaBurnTimesKeepTheirRelativeValue() {
        assertEquals(4.0e6, COAL.energyJoules(), 1e-6);
        FuelSpec planks = FuelSpec.ofBurnTicks(FuelKind.BIOMASS, 300);
        FuelSpec block = FuelSpec.ofBurnTicks(FuelKind.COAL, 16_000);
        assertEquals(1600.0 / 300.0, COAL.energyJoules() / planks.energyJoules(), 1e-12);
        assertEquals(10.0, block.energyJoules() / COAL.energyJoules(), 1e-12);
        // a 50 kW um carvao dura exatamente o tempo vanilla: 80 s
        Firebox f = firebox(SPEC);
        Pile pile = new Pile().add(COAL, 1);
        assertEquals(COAL.energyJoules(), f.step(80, 400, CAPACITY, GOOD, pile, AIR).fuelJoules(), 1e-6);
        assertEquals(FireboxState.EMPTY, f.state());
        assertEquals(FireboxStatus.NO_FUEL, f.step(1, 400, CAPACITY, GOOD, pile, AIR).status());
    }

    @Test
    void flameIsHottestWithExactAirAndDependsOnTheFuel() {
        double exact = 50_000 / CombustionMath.ENERGY_PER_AIR_KG;
        double best = CombustionMath.flameTemperature(FuelKind.COAL, exact, 50_000, AIR);
        assertTrue(best > 2300 && best < 2700, "" + best);
        for (double ratio : new double[] {0.3, 0.7, 0.95, 1.05, 1.5, 3}) {
            assertTrue(CombustionMath.flameTemperature(FuelKind.COAL, ratio * exact, 50_000, AIR) < best);
        }
        assertTrue(CombustionMath.flameTemperature(FuelKind.BIOMASS, exact, 50_000, AIR) < best);
        assertTrue(CombustionMath.flameTemperature(FuelKind.BLAZE, exact, 50_000, AIR) > best);
        assertEquals(best + 400, CombustionMath.flameTemperature(FuelKind.COAL, exact, 50_000, AIR + 400), 1e-9); // ar preaquecido
        // a chama nao depende da escala da fornalha
        assertEquals(best, CombustionMath.flameTemperature(FuelKind.COAL, 10 * exact, 500_000, AIR), 1e-9);
    }

    @Test
    void efficiencyPeaksNearExactAirAndFallsAsTheBodyHeats() {
        double[] eff = new double[4];
        double[] openings = {0.25, 0.5, 0.75, 1.0}; // razao de ar 0,5 / 1 / 1,5 / 2
        for (int i = 0; i < 4; i++) {
            CombustionStep s = firebox(SPEC).step(1, 500, CAPACITY, new FireboxControl(1, openings[i]), new Pile().add(COAL, 1), AIR);
            assertBalance(s);
            assertEquals(2 * openings[i], s.airRatio(), 1e-12);
            eff[i] = s.efficiency();
        }
        assertTrue(eff[1] > eff[0] && eff[1] > eff[2] && eff[2] > eff[3]);
        double last = 1.0;
        for (double body = 300; body < 1200; body += 100) {
            CombustionStep s = firebox(SPEC).step(1, body, CAPACITY, GOOD, new Pile().add(COAL, 1), AIR);
            assertTrue(s.efficiency() < last && s.efficiency() > 0);
            last = s.efficiency();
        }
    }

    @Test
    void lackOfAirMakesSmokeAndClosedAirSavesTheFuel() {
        Pile pile = new Pile().add(COAL, 2);
        Firebox f = firebox(SPEC);
        CombustionStep s = f.step(10, 400, CAPACITY, new FireboxControl(1, 0.25), pile, AIR);
        assertEquals(FireboxStatus.SMOKING, s.status());
        assertEquals(0.5 * s.fuelJoules(), s.unburntJoules(), 1e-6);
        FireboxState before = f.state();
        CombustionStep closed = f.step(10, 400, CAPACITY, new FireboxControl(1, 0), pile, AIR);
        assertEquals(FireboxStatus.NO_AIR, closed.status());
        assertEquals(0.0, closed.fuelJoules(), 0.0);
        assertEquals(before, f.state());
        assertEquals(FireboxStatus.OFF, f.step(10, 400, CAPACITY, FireboxControl.OFF, pile, AIR).status());
        // fornalha vazia nao retira item da pilha se nao vai queimar
        Pile full = new Pile().add(COAL, 1);
        firebox(SPEC).step(1, 400, CAPACITY, new FireboxControl(1, 0), full, AIR);
        firebox(SPEC).step(1, 400, CAPACITY, FireboxControl.OFF, full, AIR);
        firebox(SPEC).step(1, 1300, CAPACITY, GOOD, full, AIR);
        assertEquals(1, full.items.size());
    }

    @Test
    void feedSetsTheConsumptionRate() {
        for (double feed : new double[] {0.1, 0.5, 1.0}) {
            CombustionStep s = firebox(SPEC).step(10, 400, CAPACITY, new FireboxControl(feed, 1), new Pile().add(COAL, 1), AIR);
            assertEquals(feed * 500_000, s.fuelJoules(), 1e-6);
        }
    }

    @Test
    void stepsComposeAcrossItemsAndDoNotDependOnTheirSize() {
        Pile a = new Pile().add(FuelSpec.ofBurnTicks(FuelKind.BIOMASS, 100), 3).add(COAL, 1);
        Pile b = new Pile().add(FuelSpec.ofBurnTicks(FuelKind.BIOMASS, 100), 3).add(COAL, 1);
        CombustionStep big = firebox(SPEC).step(60, 400, CAPACITY, GOOD, a, AIR);
        Firebox f = firebox(SPEC);
        double body = 400;
        double fuel = 0;
        double heat = 0;
        int items = 0;
        for (int i = 0; i < 1200; i++) {
            CombustionStep s = f.step(0.05, body, CAPACITY, GOOD, b, AIR);
            assertBalance(s);
            body += s.deliveredJoules() / CAPACITY;
            fuel += s.fuelJoules();
            heat += s.deliveredJoules();
            items += s.itemsUsed();
        }
        assertEquals(4, big.itemsUsed());
        assertEquals(4, items);
        assertEquals(big.fuelJoules(), fuel, 1e-3);
        assertEquals(big.deliveredJoules(), heat, 1e-3);
    }

    @Test
    void theBodyNeverPassesTheFlameTemperature() {
        FireboxSpec open = FireboxSpec.withAirRatio(50_000, 2.0, 40, 5000); // sem corte no caminho
        Firebox f = firebox(open);
        Pile pile = new Pile().add(COAL, 1000);
        double body = 300;
        double flame = 0;
        for (int i = 0; i < 2000; i++) {
            CombustionStep s = f.step(20, body, 20_000, FireboxControl.FULL, pile, AIR);
            body += s.deliveredJoules() / 20_000;
            flame = s.flameKelvin();
            assertTrue(body <= flame + 1e-9);
        }
        assertEquals(flame, body, 0.01);
        // corpo mais quente que a chama: os gases o esfriam e o balanco ainda fecha
        CombustionStep hot = f.step(1, flame + 500, 20_000, FireboxControl.FULL, pile, AIR);
        assertTrue(hot.deliveredJoules() < 0);
        assertBalance(hot);
    }

    @Test
    void protectionStopsExactlyAtTheLimitAndRestartsAfterCooling() {
        Firebox f = firebox(SPEC);
        Pile pile = new Pile().add(COAL, 100);
        CombustionStep s = f.step(600, 1190, 50_000, GOOD, pile, AIR); // passo enorme perto do limite
        assertEquals(FireboxStatus.OVERHEAT_CUTOFF, s.status());
        assertEquals(10 * 50_000.0, s.deliveredJoules(), 1e-3);
        assertTrue(f.state().cutOff());
        assertEquals(0.0, f.step(1, 1150, 50_000, GOOD, pile, AIR).fuelJoules(), 0.0); // histerese
        assertTrue(f.step(1, 1130, 50_000, GOOD, pile, AIR).fuelJoules() > 0);
        assertFalse(f.state().cutOff());
    }

    @Test
    void lavaHeatsWithoutAirUpToItsOwnTemperature() {
        FuelSpec lava = FuelSpec.ofBurnTicks(FuelKind.LAVA, 20_000);
        FireboxSpec open = FireboxSpec.withAirRatio(50_000, 2.0, 40, 5000);
        Firebox f = firebox(open);
        Pile pile = new Pile().add(lava, 1);
        CombustionStep first = f.step(1, 300, CAPACITY, new FireboxControl(1, 0), pile, AIR);
        assertEquals(FireboxStatus.BURNING, first.status());
        assertEquals(first.fuelJoules(), first.deliveredJoules(), 1e-9); // nada pela chamine
        assertEquals(40 * 1100.0, first.fuelJoules(), 50);
        double body = 300;
        for (int i = 0; i < 5000; i++) {
            body += f.step(10, body, 10_000, new FireboxControl(1, 0), pile, AIR).deliveredJoules() / 10_000;
        }
        assertEquals(1400, body, 0.01);
        assertTrue(f.state().remainingJoules() > 0); // energia que o corpo nao aceitou continua na lava
        assertEquals(FireboxStatus.SOURCE_TOO_COLD, f.step(1, 1500, 10_000, GOOD, pile, AIR).status());
        // com um corpo frio a lava se esgota e entrega exatamente a sua energia
        Firebox g = firebox(open);
        CombustionStep all = g.step(1e5, 300, 1e9, GOOD, new Pile().add(lava, 1), AIR);
        assertEquals(lava.energyJoules(), all.deliveredJoules(), 1e-3);
        assertEquals(FireboxState.EMPTY, g.state());
        // respeita a potencia maxima
        FireboxSpec small = FireboxSpec.withAirRatio(1000, 2.0, 40, 5000);
        assertTrue(firebox(small).step(10, 300, 1e9, GOOD, new Pile().add(lava, 1), AIR).fuelJoules() <= 10_000 + 1e-6);
    }

    @Test
    void randomOperationConservesEnergyAndFuel() {
        Random r = new Random(23);
        FuelKind[] kinds = FuelKind.values();
        for (int trial = 0; trial < 50; trial++) {
            Pile pile = new Pile();
            double total = 0;
            for (int i = 0; i < 20; i++) {
                FuelSpec f = FuelSpec.ofBurnTicks(kinds[r.nextInt(kinds.length)], 50 + r.nextInt(2000));
                pile.add(f, 1);
                total += f.energyJoules();
            }
            Firebox f = firebox(SPEC);
            double used = 0;
            double body = 300;
            for (int i = 0; i < 300; i++) {
                CombustionStep s = f.step(0.05 + 10 * r.nextDouble(), body, CAPACITY,
                        new FireboxControl(r.nextInt(4) / 3.0, r.nextInt(4) / 3.0), pile, AIR);
                assertBalance(s);
                assertTrue(s.unburntJoules() >= 0 && s.flueJoules() >= -1e-6 && s.efficiency() <= 1 + 1e-12);
                used += s.fuelJoules();
                body = Math.max(300, body + s.deliveredJoules() / CAPACITY - 5 * r.nextDouble());
                assertTrue(body <= SPEC.maxOperatingKelvin() + 1e-6);
            }
            double left = f.state().remainingJoules();
            for (FuelSpec x : pile.items) {
                left += x.energyJoules();
            }
            assertEquals(total, used + left, 1e-6 * total);
        }
    }

    @Test
    void tinyFuelsAreBoundedPerStep() {
        Pile pile = new Pile().add(new FuelSpec(FuelKind.BIOMASS, 1.0), 1000);
        CombustionStep s = firebox(SPEC).step(1, 400, CAPACITY, GOOD, pile, AIR);
        assertEquals(Firebox.MAX_ITEMS_PER_STEP, s.itemsUsed());
        assertEquals(1000 - Firebox.MAX_ITEMS_PER_STEP, pile.items.size());
    }

    @Test
    void heatsABodyInTheThermalNetworkUntilItBalancesWithTheLosses() {
        ThermalNetwork n = new ThermalNetwork(10);
        int kettle = n.addBody(200_000, SurfaceExchange.of(2, ConvectionMode.STILL_AIR, SurfaceFinish.OXIDIZED_METAL), 300, 300, 0);
        Firebox f = firebox(SPEC);
        Pile pile = new Pile().add(COAL, 200);
        double delivered = 0;
        CombustionStep s = null;
        for (int i = 0; i < 12_000; i++) {
            s = f.heat(n, kettle, 1.0, GOOD, pile, AIR);
            n.advance(1.0);
            delivered += s.deliveredJoules();
        }
        assertEquals(delivered, n.suppliedJoules(), 1e-6 * delivered);
        assertEquals(s.deliveredJoules(), n.ambientLossWatts(kettle), 0.01 * s.deliveredJoules());
        double t = n.temperature(kettle);
        assertTrue(t > 500 && t < SPEC.maxOperatingKelvin(), "" + t);
        // acabou o combustivel: esfria
        pile.items.clear();
        for (int i = 0; i < 40_000; i++) {
            f.heat(n, kettle, 1.0, GOOD, pile, AIR);
            n.advance(1.0);
        }
        assertTrue(n.temperature(kettle) < 310);
    }

    @Test
    void stateSurvivesSavingAndRejectsCorruption() throws Exception {
        Firebox f = firebox(SPEC);
        f.step(10, 400, CAPACITY, GOOD, new Pile().add(COAL, 1), AIR);
        FireboxState s = f.state();
        assertEquals(s, FireboxState.fromStored(s.kind().name(), s.remainingJoules(), s.cutOff()));
        assertEquals(s, new Firebox(SPEC, s).state());
        assertEquals(FireboxState.EMPTY, FireboxState.fromStored("", 0, false));
        assertThrows(DataCorruptionException.class, () -> FireboxState.fromStored("URANIUM", 10, false));
        assertThrows(DataCorruptionException.class, () -> FireboxState.fromStored("COAL", -1, false));
        assertThrows(DataCorruptionException.class, () -> FireboxState.fromStored("COAL", Double.NaN, false));
        assertThrows(DataCorruptionException.class, () -> FireboxState.fromStored("", 10, false));
        assertThrows(DataCorruptionException.class, () -> FireboxState.fromStored("COAL", 0, false));
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> FuelSpec.ofBurnTicks(FuelKind.COAL, 0));
        assertThrows(IllegalArgumentException.class, () -> new FuelSpec(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new FireboxSpec(0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new FireboxControl(1.1, 0));
        assertThrows(IllegalArgumentException.class, () -> new FireboxControl(0, Double.NaN));
        assertThrows(IllegalStateException.class, () -> FuelKind.LAVA.heatingValueJPerKg());
        assertThrows(IllegalStateException.class, () -> FuelKind.COAL.contactKelvin());
        Pile p = new Pile();
        assertThrows(IllegalArgumentException.class, () -> firebox(SPEC).step(0, 300, 1, GOOD, p, AIR));
        assertThrows(IllegalArgumentException.class, () -> firebox(SPEC).step(1, 0, 1, GOOD, p, AIR));
    }
}
