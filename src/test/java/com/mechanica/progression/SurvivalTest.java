package com.mechanica.progression;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.testing.Json;
import com.mechanica.world.village.VillageOffer;
import com.mechanica.world.village.VillageOffer.Side;
import com.mechanica.world.village.VillageOffers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** O mod num mundo Survival: tudo tem de onde vir, e continua havendo motivo para sair de casa. */
class SurvivalTest {
    private static final Path LOOT = Crafting.DATA.resolve("loot_table/chests");

    /** De onde vem cada coisa do jogo que o mod usa. */
    private enum Source { SURFACE, MINING, ANIMALS, NETHER, FORTRESS, END }

    private static final Map<String, Source> SOURCES = sources();

    private static Map<String, Source> sources() {
        Map<Source, String> lists = Map.of(
                Source.SURFACE, "#planks #logs #wool #leaves wheat_seeds stick chest crafting_table gravel sand dirt sandstone snow_block sugar_cane paper clay_ball brick bricks dried_kelp",
                Source.MINING, "raw_iron raw_copper raw_gold iron_ingot copper_ingot gold_ingot iron_nugget iron_block copper_block coal redstone diamond stone cobblestone "
                        + "cobbled_deepslate deepslate andesite diorite granite smooth_stone furnace blast_furnace bucket hopper piston lever iron_bars iron_pickaxe shears "
                        + "glass glass_pane amethyst_shard obsidian compass",
                Source.ANIMALS, "leather bone slime_ball book ender_pearl string",
                Source.NETHER, "quartz comparator soul_sand blackstone netherite_scrap",
                Source.FORTRESS, "blaze_rod blaze_powder nether_star",
                Source.END, "shulker_shell chorus_fruit popped_chorus_fruit shulker_box");
        Map<String, Source> out = new HashMap<>();
        lists.forEach((source, items) -> {
            for (String i : items.split(" ")) {
                out.put(i.startsWith("#") ? "#minecraft:" + i.substring(1) : "minecraft:" + i, source);
            }
        });
        return out;
    }

    private static Source source(String item) {
        if (item.endsWith("_dye")) {
            return Source.SURFACE;
        }
        // as arvores do Nether tambem viram tabuas, mas ninguem depende delas
        return item.endsWith("_logs") || item.endsWith("_stems") ? Source.SURFACE : SOURCES.get(item);
    }

    private static boolean own(String item) {
        return item.startsWith("mechanica:") || Crafting.isMelt(item);
    }

    /** O que da para fazer sem as fontes proibidas. */
    private static Set<String> without(Crafting crafting, Set<Source> closed) {
        Set<String> have = new HashSet<>();
        for (boolean grew = true; grew; ) {
            grew = false;
            for (Crafting.Way w : crafting.ways) {
                if (own(w.output()) && w.inputs().stream().allMatch(i -> own(i) ? have.contains(i) : !closed.contains(source(i)))) {
                    grew |= have.add(w.output());
                }
            }
        }
        return have;
    }

    private static Map<String, Set<String>> evidence() throws IOException {
        Map<String, Set<String>> out = new TreeMap<>();
        Crafting.read(Crafting.DATA.resolve("advancement")).forEach((name, o) -> {
            if (!name.startsWith("unlock/") && !name.startsWith("gift/")) {
                Set<String> items = new TreeSet<>();
                Json.object(o.get("criteria")).values().forEach(c -> Json.list(Json.object(Json.object(c).get("conditions")).get("items"))
                        .forEach(i -> items.add(Json.object(i).get("items").toString())));
                out.put(name, items);
            }
        });
        return out;
    }

    @Test
    void everyVanillaMaterialExistsInSurvival() throws IOException {
        Set<String> unknown = new TreeSet<>();
        for (Crafting.Way w : new Crafting().ways) {
            w.inputs().stream().filter(i -> !own(i) && source(i) == null).forEach(unknown::add);
        }
        assertEquals(Set.of(), unknown);
    }

    /** Cada lugar do mundo abre uma parte da arvore; nenhum trava tudo de uma vez. */
    @Test
    void theWorldOpensTheTreeInSteps() throws IOException {
        Crafting crafting = new Crafting();
        Map<String, Set<String>> tree = evidence();
        Set<String> home = done(tree, without(crafting, Set.of(Source.NETHER, Source.FORTRESS)));
        Set<String> nether = done(tree, without(crafting, Set.of(Source.FORTRESS)));
        Set<String> all = done(tree, without(crafting, Set.of()));
        assertEquals(tree.keySet(), all);
        assertTrue(home.containsAll(Set.of("power", "processing", "foundry", "steel", "cutting", "logistics", "storage", "machining")), "" + home);
        assertFalse(home.contains("automation"));
        assertTrue(nether.containsAll(Set.of("automation", "control", "supply", "precision", "mass_production")), "" + nether);
        assertFalse(nether.contains("modular"));
        // sem couro nao ha esteira
        assertFalse(done(tree, without(crafting, Set.of(Source.ANIMALS))).contains("logistics"));
    }

    private static Set<String> done(Map<String, Set<String>> tree, Set<String> have) {
        Set<String> out = new TreeSet<>();
        tree.forEach((name, items) -> {
            if (have.containsAll(items)) {
                out.add(name);
            }
        });
        return out;
    }

    /** O que da motivo para minerar, cacar e explorar nunca sai de uma maquina. */
    @Test
    void machinesNeverReplaceExploration() throws IOException {
        Set<String> kept = Set.of("diamond", "emerald", "raw_iron", "raw_copper", "raw_gold", "coal", "redstone", "lapis_lazuli", "leather", "bone", "gunpowder", "ender_pearl",
                "slime_ball", "blaze_rod", "ghast_tear", "nether_wart", "ancient_debris", "netherite_scrap", "netherite_ingot", "echo_shard", "amethyst_shard",
                "breeze_rod", "heavy_core", "shulker_shell", "elytra", "nether_star", "totem_of_undying");
        for (Crafting.Way w : new Crafting().ways) {
            assertFalse(w.output().startsWith("minecraft:") && kept.contains(w.output().substring("minecraft:".length())), w.output());
        }
    }

    /** Ferro de cascalho e possivel, mas nunca melhor que minerar. */
    @Test
    void ironFromGravelNeverBeatsMining() throws IOException {
        Economy economy = new Economy();
        Economy.Batch crush = economy.batch("process/crusher/gravel_from_cobblestone");
        Economy.Batch sift = economy.batch("process/separator/gravel");
        double gravel = 9 / sift.expected("minecraft:iron_nugget");
        double seconds = gravel * (crush.seconds() + sift.seconds());
        double coal = gravel * (crush.coal() + sift.coal());
        assertTrue(seconds > 300, "" + seconds);
        assertTrue(coal * Economy.vanilla("coal") > economy.priceOf("minecraft:raw_iron"), "" + coal);
    }

    // ---------- baus ----------

    private record Prize(String item, double chance, double average) {}

    private static List<Prize> prizes(Map<String, Object> table) {
        List<Prize> out = new ArrayList<>();
        for (Object pool : Json.list(table.get("pools"))) {
            Map<String, Object> p = Json.object(pool);
            double chance = (Double) Json.object(Json.list(p.get("conditions")).get(0)).get("chance");
            List<Map<String, Object>> entries = Json.list(p.get("entries")).stream().map(Json::object).toList();
            double total = entries.stream().mapToDouble(e -> (Double) e.get("weight")).sum();
            for (Map<String, Object> e : entries) {
                Map<String, Object> count = Json.object(Json.object(Json.list(e.get("functions")).get(0)).get("count"));
                double min = (Double) count.get("min");
                double max = (Double) count.get("max");
                assertTrue(min >= 1 && max >= min && max <= 8, e.toString());
                out.add(new Prize(e.get("name").toString(), chance * (Double) e.get("weight") / total, (min + max) / 2));
            }
        }
        return out;
    }

    /** Todo modificador esta na lista, aponta para um bau do jogo e para uma tabela que existe, e nenhum bau recebe duas. */
    @Test
    void lootModifiersAreWired() throws IOException {
        Map<String, Map<String, Object>> modifiers = Crafting.read(Crafting.DATA.resolve("loot_modifiers"));
        Map<String, Map<String, Object>> tables = Crafting.read(LOOT);
        assertEquals(tables.keySet(), modifiers.keySet());
        Map<String, Object> global = Json.object(Json.parse(Files.readString(Crafting.DATA.resolveSibling("neoforge/loot_modifiers/global_loot_modifiers.json"))));
        assertEquals(Boolean.FALSE, global.get("replace"));
        Set<String> listed = new TreeSet<>();
        Json.list(global.get("entries")).forEach(e -> assertTrue(listed.add(e.toString().replace("mechanica:", ""))));
        assertEquals(modifiers.keySet(), listed);
        Set<String> chests = new HashSet<>();
        modifiers.forEach((name, o) -> {
            assertEquals("neoforge:add_table", o.get("type"));
            assertEquals("mechanica:chests/" + name, o.get("table"));
            Map<String, Object> condition = Json.object(Json.list(o.get("conditions")).get(0));
            List<Object> terms = condition.containsKey("terms") ? Json.list(condition.get("terms")) : List.of(condition);
            for (Object t : terms) {
                String chest = Json.object(t).get("loot_table_id").toString();
                assertTrue(chest.startsWith("minecraft:chests/") && chests.add(chest), chest);
            }
        });
    }

    /** Um bau ajuda, sem valer uma maquina; lugares mais perigosos valem mais. */
    @Test
    void chestsHelpWithoutReplacingTheWorkshop() throws IOException {
        Economy economy = new Economy();
        Set<String> made = new Crafting().reachable(Set.of());
        Map<String, Double> value = new TreeMap<>();
        Crafting.read(LOOT).forEach((name, table) -> {
            double sum = 0;
            for (Prize p : prizes(table)) {
                assertTrue(made.contains(p.item()), p.item());
                assertTrue(economy.priceOf(p.item()) * p.average() < 15, name + " " + p);
                sum += p.chance() * p.average() * economy.priceOf(p.item());
            }
            value.put(name, sum);
        });
        value.forEach((name, v) -> assertTrue(v > 0.3 && v < 5, name + " " + v));
        assertTrue(value.get("mineshaft") < value.get("stronghold") && value.get("stronghold") < value.get("end_city"), "" + value);
    }

    /** Nem baus nem aldeoes entregam uma tecnologia pronta. */
    @Test
    void findingAndBuyingNeverCompletesATechnology() throws IOException {
        Set<String> given = new HashSet<>();
        Crafting.read(LOOT).values().forEach(t -> prizes(t).forEach(p -> given.add(p.item())));
        VillageOffers.ALL.stream().filter(o -> o.side() == Side.SELLS).forEach(o -> given.add(o.item()));
        evidence().forEach((name, items) -> assertFalse(given.containsAll(items), name));
        for (String item : given) {
            boolean block = Files.exists(Path.of("src/main/resources/assets/mechanica/blockstates", item.substring("mechanica:".length()) + ".json"));
            assertTrue(!block || Set.of("mechanica:shaft", "mechanica:logic_module").contains(item), item + " e uma maquina");
        }
    }

    // ---------- aldeoes ----------

    @Test
    void tradesAreFairAndHaveNoLoop() throws IOException {
        Economy economy = new Economy();
        Set<String> professions = Set.of("armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian", "mason", "shepherd",
                "toolsmith", "weaponsmith");
        double emerald = economy.priceOf("minecraft:emerald");
        Set<String> sold = new HashSet<>();
        for (VillageOffer o : VillageOffers.ALL) {
            assertTrue(professions.contains(o.profession()), o.profession());
            double ratio = o.count() * economy.priceOf(o.item()) / (o.emeralds() * emerald);
            if (o.side() == Side.BUYS) {
                assertTrue(ratio > 0.7 && ratio < 1.05, o + " " + ratio); // vender compensa, sem ser dinheiro facil
            } else {
                sold.add(o.item());
                assertTrue(ratio < 0.4, o + " " + ratio); // comprar poupa trabalho, nao recursos
            }
        }
        VillageOffers.ALL.stream().filter(o -> o.side() == Side.BUYS).forEach(o -> assertFalse(sold.contains(o.item())));
        assertThrows(IllegalArgumentException.class, () -> new VillageOffer("toolsmith", 6, Side.BUYS, "mechanica:steel_ingot", 1, 1, 1));
    }
}
