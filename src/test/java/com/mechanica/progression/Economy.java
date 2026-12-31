package com.mechanica.progression;

import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.industrial.machining.CuttingTool;
import com.mechanica.industrial.machining.MachineTool;
import com.mechanica.industrial.machining.MachiningDefinition;
import com.mechanica.industrial.machining.MachiningMath;
import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.industrial.processing.ProcessDefinition.Ingredient;
import com.mechanica.industrial.processing.ProcessDefinition.Product;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.industrial.processing.ProcessMath;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.materials.PhysicalProperties;
import com.mechanica.testing.Json;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Quanto custa cada coisa, com as receitas e a fisica de verdade. A unidade e o lingote de ferro. O preco de um item e o do
 * jeito mais barato de faze-lo, com material, carvao e desgaste da ferramenta; o preco das maquinas fica de fora, porque elas
 * servem para sempre.
 */
public final class Economy {
    private static final Path OWN = Crafting.DATA.resolve("mechanica");
    private static final int COAL_BURN_TICKS = 1600;
    /** Energia de um carvao (J). */
    static final double COAL_JOULES = FuelSpec.ofBurnTicks(FuelKind.COAL, COAL_BURN_TICKS).energyJoules();
    /** Quanto do carvao vira trabalho no eixo do motor pequeno. */
    static final double ENGINE = EngineSpec.STANDARD.torque().efficiency();
    /** Carvao por lingote numa fornalha do jogo: 200 ticks. */
    static final double FURNACE_COAL = 200.0 / COAL_BURN_TICKS;
    /** Carvao por lingote derretido com o cadinho trabalhando cheio; EconomyTest mede e confere. */
    static final double MELT_COAL = 0.4;
    /** Carvao por lingote no forno de tratamento, um de cada vez; EconomyTest mede e confere. */
    static final double HEAT_COAL = 0.9;

    /** Preco dos itens do jogo: quanto trabalho da consegui-los, em lingotes de ferro. Escolha de gameplay. */
    private static final Map<String, Double> VANILLA = Map.ofEntries(Map.entry("slime_ball", 0.5), Map.entry("book", 0.6), Map.entry("paper", 0.1), Map.entry("raw_iron", 0.875), Map.entry("iron_ingot", 1.0), Map.entry("iron_nugget", 1.0 / 9),
            Map.entry("raw_copper", 0.375), Map.entry("copper_ingot", 0.5), Map.entry("coal", 0.5), Map.entry("redstone", 0.4), Map.entry("quartz", 0.6),
            Map.entry("diamond", 12.0), Map.entry("leather", 0.8), Map.entry("brick", 0.2), Map.entry("bricks", 0.8), Map.entry("glass", 0.15),
            Map.entry("glass_pane", 0.06), Map.entry("piston", 1.9), Map.entry("blast_furnace", 6.5), Map.entry("furnace", 0.4), Map.entry("smooth_stone", 0.2),
            Map.entry("bucket", 3.0), Map.entry("hopper", 5.6), Map.entry("chest", 0.6), Map.entry("comparator", 1.9), Map.entry("lever", 0.1),
            Map.entry("iron_pickaxe", 3.1), Map.entry("iron_axe", 3.1), Map.entry("shears", 2.0), Map.entry("iron_bars", 0.375), Map.entry("iron_block", 9.0),
            Map.entry("raw_gold", 2.0), Map.entry("gold_ingot", 2.2), Map.entry("blaze_rod", 2.0), Map.entry("bone", 0.3), Map.entry("emerald", 4.0));
    /** Durabilidade das ferramentas, igual a de ModItems. */
    static final Map<String, Double> TOOL_LIFE = Map.of("mechanica:steel_tool_bit", 400.0, "mechanica:hardened_tool_bit", 1500.0, "mechanica:diamond_tool_bit", 5000.0);
    /** Preco aproximado delas; EconomyTest confere com o calculado. */
    static final Map<String, Double> TOOL_PRICE = Map.of("mechanica:steel_tool_bit", 3.5, "mechanica:hardened_tool_bit", 5.0, "mechanica:diamond_tool_bit", 15.0);
    private static final double LOG = 0.2;
    private static final double PLANK = LOG / 4;
    private static final double OTHER_VANILLA = 0.05;

    /**
     * Um jeito de fazer algo.
     *
     * @param coal carvao gasto por lote
     * @param seconds tempo de maquina por lote
     * @param extra outros custos, em lingotes: desgaste da ferramenta
     */
    record Batch(String id, String machine, List<Ingredient> inputs, List<Product> outputs, double coal, double seconds, double extra) {
        double expected(String item) {
            return outputs.stream().filter(o -> o.item().equals(item)).mapToDouble(o -> o.count() * o.chance()).sum();
        }
    }

    final List<Batch> batches = new ArrayList<>();
    final Map<String, Double> price = new TreeMap<>();

    public Economy() throws IOException {
        bench();
        processes();
        machining();
        metallurgy();
        settle();
    }

    private static double number(Map<String, Object> o, String key, double missing) {
        return o.get(key) instanceof Double d ? d : missing;
    }

    private static String text(Map<String, Object> o, String key) {
        return o.get(key) == null ? "" : o.get(key).toString();
    }

    private static List<Ingredient> inputs(Map<String, Object> o) {
        return Json.list(o.get("inputs")).stream().map(Json::object).map(i -> new Ingredient(text(i, "item"), (int) number(i, "count", 1))).toList();
    }

    private static List<Product> outputs(Map<String, Object> o) {
        return Json.list(o.get("outputs")).stream().map(Json::object).map(i -> new Product(text(i, "item"), (int) number(i, "count", 1), number(i, "chance", 1)))
                .toList();
    }

    private static PhysicalProperties material(String id) throws IOException {
        Map<String, Double> values = new HashMap<>();
        Json.object(Crafting.read(OWN.resolve("material")).get(id.substring(id.indexOf(':') + 1)).get("properties")).forEach((k, v) -> values.put(k, (Double) v));
        return PhysicalProperties.fromMap(values).orElseThrow();
    }

    private void bench() throws IOException {
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(Crafting.DATA.resolve("recipe")).entrySet()) {
            Map<String, Object> o = e.getValue();
            Map<String, Integer> count = new LinkedHashMap<>();
            Map<String, Object> key = Json.object(o.get("key"));
            for (Object row : Json.list(o.get("pattern"))) {
                for (char c : row.toString().toCharArray()) {
                    if (c != ' ') {
                        count.merge(ingredient(key.get(String.valueOf(c))), 1, Integer::sum);
                    }
                }
            }
            boolean furnace = o.containsKey("ingredient");
            if (furnace) {
                count.put(ingredient(o.get("ingredient")), 1);
            }
            Map<String, Object> result = Json.object(o.get("result"));
            batches.add(new Batch("recipe/" + e.getKey(), furnace ? "furnace" : "bench", count.entrySet().stream().map(i -> new Ingredient(i.getKey(), i.getValue())).toList(),
                    List.of(new Product(text(result, "id"), (int) number(result, "count", 1), 1)), furnace ? FURNACE_COAL : 0, furnace ? 10 : 0, 0));
        }
    }

    private static String ingredient(Object v) {
        Map<String, Object> o = Json.object(v);
        return o.containsKey("item") ? text(o, "item") : "#" + text(o, "tag");
    }

    private static double shaftCoal(double joules) {
        return joules / ENGINE / COAL_JOULES;
    }

    private void processes() throws IOException {
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(OWN.resolve("process")).entrySet()) {
            Map<String, Object> o = e.getValue();
            Map<String, Object> c = Json.object(o.get("properties"));
            ProcessDefinition d = new ProcessDefinition(text(o, "machine"), inputs(o), outputs(o), text(o, "material"),
                    c.isEmpty() ? ProcessDefinition.Custom.NONE : new ProcessDefinition.Custom(number(c, "density", 0), number(c, "hardness", 0), number(c, "tensile_mpa", 0)),
                    number(o, "volume", 0), number(o, "feed_mm", 0), number(o, "product_mm", 0), number(o, "strain", 0));
            ProcessKind kind = ProcessKind.byId(d.machine()).orElseThrow();
            MachineWork.Job job = ProcessMath.job(e.getKey(), kind, d, d.material().isEmpty() ? null : material(d.material()));
            batches.add(new Batch("process/" + e.getKey(), d.machine(), d.inputs(), d.outputs(), shaftCoal(job.joules()), job.joules() / kind.spec().ratedWatts(), 0));
        }
    }

    /** Usa a ferramenta mais simples que serve. */
    private void machining() throws IOException {
        List<CuttingTool> tools = Crafting.read(OWN.resolve("cutting_tool")).values().stream()
                .map(o -> new CuttingTool(text(o, "item"), number(o, "hardness", 0), number(o, "finish", 1))).sorted((a, b) -> Double.compare(a.hardness(), b.hardness())).toList();
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(OWN.resolve("machining")).entrySet()) {
            Map<String, Object> o = e.getValue();
            MachiningDefinition d = new MachiningDefinition(text(o, "machine"), inputs(o), outputs(o), text(o, "material"), number(o, "removed_cm3", 0),
                    number(o, "energy_j", 0), number(o, "tolerance_mm", 0));
            MachineTool machine = MachineTool.byId(d.machine()).orElseThrow();
            PhysicalProperties m = machine.cuts() ? material(d.material()) : null;
            for (CuttingTool t : machine.cuts() ? tools : java.util.Collections.<CuttingTool>singletonList(null)) {
                MachiningMath.Mounted mounted = t == null ? MachiningMath.Mounted.NONE : new MachiningMath.Mounted(t, 0);
                if (MachiningMath.refusal(machine, d, m, mounted, 0).isEmpty()) {
                    double joules = MachiningMath.job(e.getKey(), machine, d, m, mounted, 0).joules();
                    double wear = t == null ? 0 : MachiningMath.toolDamage(machine, d, m, t) / TOOL_LIFE.get(t.item()) * TOOL_PRICE.get(t.item());
                    batches.add(new Batch("machining/" + e.getKey(), d.machine(), d.inputs(), d.outputs(), shaftCoal(joules), joules / machine.spec().ratedWatts(), wear));
                    break;
                }
            }
        }
    }

    /** Fundir e vazar: o molde nao se gasta. Uma liga leva os metais na proporcao dela. */
    private void metallurgy() throws IOException {
        // o que entra na fundicao por material; as ligas das ligas (veridium leva aco, zenithium leva veridium) entram em lingote
        Map<String, String> ingot = Map.ofEntries(Map.entry("mechanica:iron", "minecraft:raw_iron"), Map.entry("mechanica:copper", "minecraft:raw_copper"),
                Map.entry("mechanica:gold", "minecraft:raw_gold"), Map.entry("mechanica:coal", "mechanica:coal_dust"), Map.entry("mechanica:redstone", "minecraft:redstone"),
                Map.entry("mechanica:netherite", "minecraft:netherite_scrap"), Map.entry("mechanica:blaze", "minecraft:blaze_powder"),
                Map.entry("mechanica:shulker", "minecraft:shulker_shell"), Map.entry("mechanica:chorus", "minecraft:popped_chorus_fruit"),
                Map.entry("mechanica:steel", "mechanica:steel_ingot"), Map.entry("mechanica:veridium", "mechanica:veridium_ingot"));
        Map<String, Double> weight = new HashMap<>();
        for (String m : ingot.keySet()) {
            weight.put(m, material(m).density());
        }
        Map<String, Map<String, Object>> alloys = new HashMap<>();
        Crafting.read(OWN.resolve("alloy")).values().forEach(o -> alloys.put(text(o, "result"), Json.object(o.get("parts"))));
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(OWN.resolve("casting")).entrySet()) {
            Map<String, Object> o = e.getValue();
            String metal = text(o, "material");
            double ingots = number(o, "ingots", 1);
            // cem pecas de uma vez, para as fracoes de lingote caberem em numeros inteiros
            int scale = 100;
            List<Ingredient> in = new ArrayList<>();
            if (alloys.containsKey(metal)) {
                double kilograms = ingots * material(metal).density();
                for (Map.Entry<String, Object> part : alloys.get(metal).entrySet()) {
                    in.add(new Ingredient(ingot.get(part.getKey()), (int) Math.ceil(scale * kilograms * (Double) part.getValue() / weight.get(part.getKey()))));
                }
            } else {
                in.add(new Ingredient(ingot.get(metal), (int) Math.round(scale * ingots)));
            }
            batches.add(new Batch("casting/" + e.getKey(), "foundry", in, List.of(new Product(text(o, "output"), scale * (int) number(o, "count", 1), 1)),
                    scale * MELT_COAL * ingots, 0, 0));
        }
        for (Map.Entry<String, Map<String, Object>> e : Crafting.read(OWN.resolve("heat_treatment")).entrySet()) {
            Map<String, Object> o = e.getValue();
            batches.add(new Batch("heat/" + e.getKey(), "heat_treater", List.of(new Ingredient(text(o, "input"), 1)), List.of(new Product(text(o, "output"), 1, 1)),
                    HEAT_COAL * number(o, "ingots", 1), 0, 0));
        }
    }

    static double vanilla(String item) {
        if (item.endsWith("_logs") || item.endsWith(":logs") || item.endsWith("_stems")) {
            return LOG;
        }
        return item.endsWith("planks") ? PLANK : VANILLA.getOrDefault(item.replace("minecraft:", ""), OTHER_VANILLA);
    }

    public double priceOf(String item) {
        return item.startsWith("mechanica:") ? price.getOrDefault(item, Double.POSITIVE_INFINITY) : vanilla(item);
    }

    double materials(Batch b) {
        return b.inputs().stream().mapToDouble(i -> i.count() * priceOf(i.item())).sum();
    }

    /** Material, carvao e ferramenta de um lote. */
    double cost(Batch b) {
        return materials(b) + b.coal() * vanilla("coal") + b.extra();
    }

    /** Repete ate os precos pararem de cair. Se nao pararem, ha um ciclo que cria valor do nada. */
    private void settle() {
        for (int round = 0; round < 200; round++) {
            boolean changed = false;
            for (Batch b : batches) {
                double cost = cost(b);
                for (Product p : b.outputs()) {
                    double each = cost / b.expected(p.item());
                    if (p.item().startsWith("mechanica:") && each < priceOf(p.item()) - 1e-9) {
                        price.put(p.item(), each);
                        changed = true;
                    }
                }
            }
            if (!changed) {
                return;
            }
        }
        throw new IllegalStateException("um ciclo de receitas cria valor do nada");
    }

    Batch batch(String id) {
        return batches.stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException(id));
    }
}
