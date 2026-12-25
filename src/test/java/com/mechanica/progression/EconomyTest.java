package com.mechanica.progression;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.metallurgy.Foundry;
import com.mechanica.industrial.metallurgy.HeatTreatment;
import com.mechanica.industrial.metallurgy.MeltProperties;
import com.mechanica.industrial.metallurgy.MetalUnits;
import com.mechanica.industrial.metallurgy.TreatmentFurnace;
import com.mechanica.industrial.modular.ModularLayout;
import com.mechanica.industrial.modular.ModularPerformance;
import com.mechanica.industrial.modular.ModuleKind;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.testing.Json;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.FuelSupply;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Equilibrio economico: a automacao rende, mas pede investimento. */
class EconomyTest {
    private static final double INGOT = MetalUnits.kilograms(1, 7870);
    private static final double DT = 0.05;
    private static final double AMBIENT = 293;
    private static final double MINUTE = 60;
    private static final double HOUR = 3600;

    private final Economy economy = new Economy();

    EconomyTest() throws IOException {}

    private double price(String item) {
        return economy.priceOf("mechanica:" + item);
    }

    private static final class Coal implements FuelSupply {
        int used;

        @Override
        public Optional<FuelSpec> peek() {
            return Optional.of(new FuelSpec(FuelKind.COAL, Economy.COAL_JOULES));
        }

        @Override
        public void take() {
            used++;
        }
    }

    /** Os dois numeros de carvao da conta saem da fisica dos fornos. */
    @Test
    void coalPerIngotComesFromTheFurnaces() {
        MeltProperties iron = new MeltProperties(449, 1811, 247_000);
        Foundry foundry = new Foundry(Foundry.crucible(AMBIENT, id -> iron), FireboxState.EMPTY);
        Coal coal = new Coal();
        double full = 14 * INGOT;
        double load = full;
        double melted = 0;
        for (int round = 0; round < 10; round++) {
            foundry.charge().add("iron", load, AMBIENT);
            while (foundry.charge().meltedKilograms("iron") < full - 1e-9) {
                foundry.tick(true, coal, List.of(), AMBIENT, DT);
            }
            melted += load;
            load = 0.9 * full;
            foundry.charge().pourOut("iron", load);
        }
        assertEquals(Economy.MELT_COAL, coal.used / (melted / INGOT), 0.05);

        TreatmentFurnace furnace = new TreatmentFurnace(new TreatmentFurnace.State(TreatmentFurnace.Phase.EMPTY, AMBIENT, 0), FireboxState.EMPTY);
        Coal other = new Coal();
        int pieces = 20;
        for (int i = 0; i < pieces; i++) {
            furnace.load(AMBIENT);
            while (furnace.state().phase() != TreatmentFurnace.Phase.DONE) {
                furnace.tick(new HeatTreatment(1120, 10, true), INGOT, 470, true, true, other, AMBIENT, DT);
            }
            furnace.unload(AMBIENT);
        }
        assertEquals(Economy.HEAT_COAL, (double) other.used / pieces, 0.1);
    }

    /** O construtor ja falha se um ciclo criar valor. Aqui: tudo tem preco, e derreter nao devolve mais do que custou. */
    @Test
    void nothingIsFree() throws IOException {
        for (Economy.Batch b : economy.batches) {
            double pieces = b.id().startsWith("casting/") ? 100.0 : 1.0; // a fundicao e contada de cem em cem pecas
            assertTrue(economy.cost(b) > 0 && economy.cost(b) / pieces < 1000, b.id() + " " + economy.cost(b));
        }
        Map<String, Double> raw = Map.of("mechanica:iron", economy.priceOf("minecraft:raw_iron"), "mechanica:copper", economy.priceOf("minecraft:raw_copper"));
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(Crafting.DATA.resolve("mechanica/charge")).entrySet()) {
            Map<String, Object> o = e.getValue();
            String item = String.valueOf(o.get("item"));
            Double metal = raw.get(String.valueOf(o.get("material")));
            // o po rende mais que o minerio de proposito: e o ganho da moagem
            if (metal != null && item.startsWith("mechanica:") && !item.endsWith("_dust")) {
                assertTrue(economy.priceOf(item) >= (Double) o.get("ingots") * metal, item);
            }
        }
    }

    /** Tempo de queima (ticks) ganho por tora: o briquete compensa mais que a serragem solta, e nao passa do carvao vegetal. */
    @Test
    void briquettesAreWorthMakingButNotFreeEnergy() throws IOException {
        Map<String, Object> fuels = Json.object(Json.object(Json.parse(java.nio.file.Files.readString(Crafting.DATA.resolveSibling("neoforge/data_maps/item/furnace_fuels.json")))).get("values"));
        double sawdust = (Double) Json.object(fuels.get("mechanica:sawdust")).get("burn_time");
        double briquette = (Double) Json.object(fuels.get("mechanica:fuel_briquette")).get("burn_time");
        double coal = Economy.COAL_JOULES / FuelSpec.ofBurnTicks(FuelKind.COAL, 1).energyJoules();
        Economy.Batch shred = economy.batch("process/shredder/sawdust_from_logs");
        Economy.Batch press = economy.batch("process/compactor/fuel_briquette");
        double perLog = shred.expected("mechanica:sawdust");
        double needed = press.inputs().get(0).count();
        double loose = perLog * sawdust - shred.coal() * coal;
        double pressed = perLog / needed * (briquette - press.coal() * coal) - shred.coal() * coal;
        double charcoal = coal - 200;
        assertTrue(pressed > 1.5 * loose, pressed + " " + loose);
        assertTrue(pressed < charcoal, pressed + " " + charcoal);
    }

    /** Em serie sai mais barato que na bancada, mas o material continua sendo o grosso do custo. */
    @Test
    void seriesSavesMaterial() {
        for (String item : List.of("conveyor", "sensor", "logic_module")) {
            Economy.Batch bench = economy.batch("recipe/" + item);
            Economy.Batch series = economy.batch("machining/assembler/" + item);
            double ratio = economy.cost(series) / series.expected("mechanica:" + item) / (economy.cost(bench) / bench.expected("mechanica:" + item));
            assertTrue(ratio > 0.5 && ratio < 0.95, item + " " + ratio);
        }
    }

    /** A energia aparece na conta das pecas, sem mandar nela. */
    @Test
    void energyMattersButMaterialRules() {
        for (Economy.Batch b : economy.batches) {
            if (b.id().startsWith("machining/") && !b.id().endsWith("_planks")) {
                double share = b.coal() * Economy.vanilla("coal") / economy.cost(b);
                assertTrue(share < 0.2, b.id() + " " + share);
            }
        }
    }

    /** Ferramenta melhor custa mais e sai mais barata por uso. */
    @Test
    void betterToolsPayOff() {
        double steel = price("steel_tool_bit");
        double hardened = price("hardened_tool_bit");
        double diamond = price("diamond_tool_bit");
        assertTrue(steel < hardened && hardened < diamond);
        assertTrue(hardened / Economy.TOOL_LIFE.get("mechanica:hardened_tool_bit") < steel / Economy.TOOL_LIFE.get("mechanica:steel_tool_bit"));
        Economy.TOOL_PRICE.forEach((item, assumed) -> assertEquals(assumed, economy.priceOf(item), 0.25 * assumed, item));
    }

    /** A primeira oficina cabe numa ida a mina; cada etapa custa mais que a anterior. */
    @Test
    void investmentGrowsStepByStep() {
        assertTrue(price("fuel_engine") + price("press") < 24);
        List<String> steps = List.of("press", "saw", "lathe", "mill", "processor_core", "engine_core");
        for (int i = 1; i < steps.size(); i++) {
            assertTrue(price(steps.get(i - 1)) < price(steps.get(i)), steps.get(i));
        }
    }

    /** Segundos de trabalho ate a maquina devolver o que custou, com o motor incluido. */
    private double payback(String machine, double gainPerBatch, double seconds) {
        return (price(machine) + price("fuel_engine")) / gainPerBatch * seconds;
    }

    private double grinderGain(String metal) {
        Economy.Batch b = economy.batch("process/grinder/" + metal + "_dust");
        // fundir custa igual com minerio ou com po, entao a diferenca e so o que rende a mais
        return b.expected("mechanica:" + metal + "_dust") * economy.priceOf("minecraft:raw_" + metal) - economy.cost(b);
    }

    /** O moedor e a serra se pagam: nem na hora, nem nunca. */
    @Test
    void machinesPayForThemselves() {
        double iron = payback("grinder", grinderGain("iron"), economy.batch("process/grinder/iron_dust").seconds());
        assertTrue(iron > 20 * MINUTE && iron < 2 * HOUR, "ferro " + iron);
        double copper = grinderGain("copper");
        assertTrue(copper > 0, "cobre " + copper);
        Economy.Batch saw = economy.batch("machining/saw/oak_planks");
        double extraPlanks = saw.expected("minecraft:oak_planks") - 4;
        double gain = extraPlanks * Economy.vanilla("minecraft:oak_planks") + saw.expected("mechanica:sawdust") * price("sawdust") - saw.coal() * Economy.vanilla("coal")
                - saw.extra();
        assertTrue(gain > 0, "serra " + gain);
    }

    private static ModularLayout layout(Map<ModuleKind, Integer> counts) {
        return new ModularLayout(counts, List.of());
    }

    private double modules(Map<ModuleKind, Integer> counts) {
        return counts.entrySet().stream().mapToDouble(e -> e.getValue() * price(e.getKey().name().toLowerCase(java.util.Locale.ROOT) + "_module")).sum();
    }

    /** Preco por kW no eixo, com um carregador para abastecer cada motor. */
    private double enginePerKilowatt(int size) {
        Map<ModuleKind, Integer> counts = Map.of(ModuleKind.CASING, 2 + size, ModuleKind.BURNER, size, ModuleKind.TURBINE, 2 * size, ModuleKind.BEARING, size);
        EngineSpec engine = ModularPerformance.engine(layout(counts));
        double kilowatts = engine.torque().ratedInputPower() * engine.torque().efficiency() / 1000;
        return (price("engine_core") + modules(counts) + price("item_loader")) / kilowatts;
    }

    /** O motor grande so compensa quando a fabrica cresce. */
    @Test
    void largeEngineIsWorthItOnlyAtScale() {
        EngineSpec small = EngineSpec.STANDARD;
        double kilowatts = small.torque().ratedInputPower() * small.torque().efficiency() / 1000;
        double single = (price("fuel_engine") + price("item_loader")) / kilowatts;
        assertTrue(enginePerKilowatt(1) > single, enginePerKilowatt(1) + " " + single);
        assertTrue(enginePerKilowatt(3) < single, enginePerKilowatt(3) + " " + single);
    }

    private double processorPerUnit(ProcessKind kind, int drives, int bearings) {
        Map<ModuleKind, Integer> counts = Map.of(ModuleKind.CASING, 2 + drives / 2, ModuleKind.DRIVE, drives, ModuleKind.BEARING, bearings);
        double scale = ModularPerformance.processorScale(kind, layout(counts));
        return (price("processor_core") + modules(counts) + price("item_loader")) / scale;
    }

    /** O mesmo para o processamento em massa. */
    @Test
    void largeProcessorIsWorthItOnlyAtScale() {
        for (ProcessKind kind : List.of(ProcessKind.CRUSHER, ProcessKind.GRINDER)) {
            double single = price(kind.name().toLowerCase(java.util.Locale.ROOT)) + price("item_loader");
            assertTrue(processorPerUnit(kind, 1, 1) > 1.5 * single, kind + " " + processorPerUnit(kind, 1, 1) + " " + single);
            assertTrue(processorPerUnit(kind, 12, 3) < single, kind + " " + processorPerUnit(kind, 12, 3) + " " + single);
        }
    }
}
