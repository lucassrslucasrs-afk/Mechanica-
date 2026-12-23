package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.metallurgy.*;
import com.mechanica.thermal.combustion.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MetallurgyTest {
    private static final double DT = 0.05;
    private static final double INF = Double.POSITIVE_INFINITY;
    private static final Map<String, MeltProperties> METALS = Map.of(
            "iron", new MeltProperties(449, 1811, 247_000), "copper", new MeltProperties(385, 1358, 205_000),
            "coal", new MeltProperties(1260, INF, 0), "steel", new MeltProperties(470, 1700, 250_000));
    private static final Alloy STEEL = new Alloy("steel", Map.of("iron", 0.98, "coal", 0.02), 1811, 0.5);
    private static final double INGOT = MetalUnits.kilograms(1, 7870);

    private static final class Coal implements FuelSupply {
        int items;

        Coal(int items) {
            this.items = items;
        }

        @Override
        public Optional<FuelSpec> peek() {
            return items > 0 ? Optional.of(new FuelSpec(FuelKind.COAL, 4e6)) : Optional.empty();
        }

        @Override
        public void take() {
            items--;
        }
    }

    // ---------- fusao ----------

    @Test
    void meltingHoldsTheTemperatureAndEnergyIsExact() {
        MetalCharge c = new MetalCharge(1000, 293, METALS::get);
        c.add("iron", 2, 293);
        c.add("copper", 1, 293);
        double start = c.enthalpy();
        c.heat(c.capacity() * (1358 - 293));
        assertEquals(1358, c.kelvin(), 1e-9);
        c.heat(0.5 * 205_000);
        assertEquals(1358, c.kelvin(), 1e-9);
        assertEquals(0.5, c.meltedKilograms("copper"), 1e-9);
        c.heat(5e6);
        assertEquals(2, c.meltedKilograms("iron"), 1e-12);
        double added = c.enthalpy() - start;
        c.heat(-added);
        assertEquals(293, c.kelvin(), 1e-6);
        assertEquals(0, c.meltedKilograms("iron") + c.meltedKilograms("copper"), 1e-9);
        assertEquals(1000 * 1065 + 2 * 449 * 1065 + 385 * 1065 + 0.5 * 205_000 + 5e6, added, 1e-3);
        c.heat(-1e12);
        assertTrue(c.kelvin() > 0);
    }

    @Test
    void coldMetalFreezesTheBath() {
        MetalCharge c = new MetalCharge(100, 1850, METALS::get);
        c.pourIn("iron", 2, 1850);
        double before = c.enthalpy();
        c.add("iron", 0.5, 293);
        assertEquals(before + 0.5 * 449 * 293, c.enthalpy(), 1e-6);
        assertEquals(1811, c.kelvin(), 1e-9);
        assertTrue(c.meltedKilograms("iron") < 2);
        assertEquals(2.5, c.kilograms("iron"), 1e-12);
    }

    @Test
    void alloyNeedsHeatAndTheRightProportion() {
        MetalCharge c = new MetalCharge(4000, 293, METALS::get);
        c.add("iron", 9.8, 293);
        c.add("coal", 0.1, 293); // so da para metade
        assertEquals(0, c.react(STEEL, 1), 0);
        c.heat(3e7);
        double h = c.enthalpy();
        double mass = c.totalKilograms();
        double made = 0;
        for (int i = 0; i < 1000; i++) {
            made += c.react(STEEL, DT);
        }
        assertEquals(5, made, 1e-6);
        assertEquals(mass, c.totalKilograms(), 1e-6);
        assertEquals(h, c.enthalpy(), 1);
        assertEquals(4.9, c.kilograms("iron"), 1e-6);
        assertFalse(c.holdsIngredients(STEEL));
        assertThrows(IllegalArgumentException.class, () -> new Alloy("x", Map.of("a", 0.5, "b", 0.4), 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Alloy("a", Map.of("a", 0.5, "b", 0.5), 1, 1));
    }

    // ---------- fundicao ----------

    private static Foundry foundry() {
        return new Foundry(Foundry.crucible(293, METALS::get), FireboxState.EMPTY);
    }

    @Test
    void meltsIronWithCoalInMinutes() {
        Foundry f = foundry();
        Coal coal = new Coal(64);
        f.charge().add("iron", 8 * INGOT, 293);
        double seconds = 0;
        while (f.charge().meltedKilograms("iron") < 8 * INGOT - 1e-9 && seconds < 3600) {
            f.tick(true, coal, List.of(), 293, DT);
            seconds += DT;
        }
        assertTrue(seconds > 60 && seconds < 400, "" + seconds);
        assertTrue(64 - coal.items <= 12, "" + (64 - coal.items));
        for (int i = 0; i < 20 * 600; i++) {
            f.tick(true, coal, List.of(), 293, DT);
        }
        assertEquals(1891, f.charge().kelvin(), 15); // mantem um pouco acima da fusao
        int kept = coal.items;
        f.charge().pourOut("iron", 100);
        for (int i = 0; i < 20 * 600; i++) {
            f.tick(true, coal, List.of(), 293, DT);
        }
        assertTrue(kept - coal.items <= 1); // vazia, nao queima
        assertTrue(f.charge().kelvin() < 1400);
    }

    @Test
    void makesSteelBeforePouring() {
        Foundry f = foundry();
        Coal coal = new Coal(64);
        f.charge().add("iron", 8 * INGOT, 293);
        f.charge().add("coal", MetalUnits.kilograms(1, 1300), 293);
        boolean early = false;
        for (int i = 0; i < 20 * 600; i++) {
            f.tick(true, coal, List.of(STEEL), 293, DT);
            early |= f.charge().holdsIngredients(STEEL) && f.pourable(m -> true).isPresent();
        }
        assertFalse(early);
        assertEquals("steel", f.pourable(m -> true).orElseThrow());
        assertTrue(f.charge().meltedKilograms("steel") > 6.9, "" + f.charge().contents());
        assertTrue(f.pourable("copper"::equals).isEmpty());
        assertFalse(f.fits(20));
    }

    @Test
    void withoutFuelNothingMelts() {
        Foundry f = foundry();
        f.charge().add("copper", 1, 293);
        f.tick(true, new Coal(0), List.of(), 293, DT);
        assertEquals(FireboxStatus.NO_FUEL, f.fireStatus());
        assertEquals(293, f.charge().kelvin(), 1e-9);
        f.tick(false, new Coal(5), List.of(), 293, DT);
        assertEquals(FireboxStatus.OFF, f.fireStatus());
    }

    // ---------- molde ----------

    @Test
    void castingFillsSolidifiesAndWaterIsFaster() {
        double[] time = new double[2];
        for (int w = 0; w < 2; w++) {
            MetalCharge bath = new MetalCharge(4000, 1890, METALS::get);
            bath.pourIn("iron", 3, 1890);
            CastingMold m = new CastingMold(293, METALS::get);
            m.begin("iron", INGOT);
            while (!m.ready() && time[w] < 1000) {
                m.pourFrom(bath, DT);
                m.cool(293, w == 1, DT);
                time[w] += DT;
            }
            assertEquals(3 - INGOT, bath.totalKilograms(), 1e-6);
            assertEquals(INGOT, m.charge().totalKilograms(), 1e-6);
            m.release();
            assertTrue(m.empty());
        }
        assertTrue(time[0] > 20 && time[0] < 120, "" + time[0]);
        assertTrue(time[1] < 0.35 * time[0], time[1] + " / " + time[0]);
        CastingMold half = new CastingMold(293, METALS::get);
        half.begin("iron", 1);
        assertThrows(IllegalStateException.class, half::release);
        assertThrows(IllegalStateException.class, () -> half.begin("iron", 1));
    }

    // ---------- tratamento ----------

    @Test
    void quenchingNeedsTimeAtTemperatureAndWater() {
        HeatTreatment harden = new HeatTreatment(1100, 10, true);
        TreatmentFurnace f = new TreatmentFurnace(new TreatmentFurnace.State(TreatmentFurnace.Phase.EMPTY, 293, 0), FireboxState.EMPTY);
        f.load(293);
        Coal coal = new Coal(10);
        double seconds = 0;
        double hot = 0;
        while (f.state().phase() != TreatmentFurnace.Phase.COOLING && seconds < 600) {
            f.tick(harden, INGOT, 470, true, false, coal, 293, DT);
            seconds += DT;
            hot = Math.max(hot, f.state().kelvin());
        }
        assertTrue(seconds > 30 && seconds < 300, "" + seconds);
        assertTrue(hot < 1200);
        for (int i = 0; i < 100; i++) {
            assertFalse(f.tick(harden, INGOT, 470, true, false, coal, 293, DT)); // esperando agua
        }
        assertTrue(f.state().kelvin() > 1000);
        double cooling = 0;
        while (f.state().phase() != TreatmentFurnace.Phase.DONE && cooling < 600) {
            assertTrue(f.tick(harden, INGOT, 470, true, true, coal, 293, DT));
            cooling += DT;
        }
        assertTrue(cooling < 15, "" + cooling);
        assertThrows(IllegalStateException.class, () -> f.load(293));
        f.unload(293);
        // recozer: no ar, bem mais devagar
        HeatTreatment anneal = new HeatTreatment(900, 10, false);
        f.load(293);
        double slow = 0;
        while (f.state().phase() != TreatmentFurnace.Phase.DONE && slow < 1000) {
            assertTrue(f.tick(anneal, INGOT, 470, true, false, coal, 293, DT));
            slow += f.state().phase() == TreatmentFurnace.Phase.COOLING ? DT : 0;
        }
        assertTrue(slow > 5 * cooling && slow < 200, slow + " " + cooling);
    }
}
