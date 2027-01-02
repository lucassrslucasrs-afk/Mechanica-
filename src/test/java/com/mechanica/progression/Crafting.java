package com.mechanica.progression;

import com.mechanica.industrial.machining.MachiningMath;
import com.mechanica.testing.Json;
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
import java.util.stream.Stream;

/**
 * Todas as formas de obter itens do mod, lidas dos arquivos de verdade: bancada, maquinas, usinagem, fundicao e forno. Itens
 * do jogo contam como sempre disponiveis.
 */
public final class Crafting {
    static final Path DATA = Path.of("src/main/resources/data/mechanica");
    private static final Path OWN = DATA.resolve("mechanica");
    /** Metal derretido dentro da fundicao, tratado como um item. */
    private static final String MELT = "melt:";

    /** @param inputs tudo o que precisa existir, inclusive maquinas e ferramentas */
    public record Way(Set<String> inputs, String output) {}

    final List<Way> ways = new ArrayList<>();
    /** Receitas de bancada e fornalha, por nome de arquivo. */
    final Map<String, Way> recipes = new TreeMap<>();

    public Crafting() throws IOException {
        read(DATA.resolve("recipe")).forEach(this::recipe);
        read(OWN.resolve("process")).forEach((name, o) -> machine(o, Set.of()));
        machining();
        read(OWN.resolve("charge")).forEach((name, o) -> add(Set.of(text(o, "item"), "mechanica:foundry"), MELT + text(o, "material")));
        read(OWN.resolve("alloy")).forEach((name, o) -> {
            Set<String> in = new HashSet<>(Set.of("mechanica:foundry"));
            Json.object(o.get("parts")).keySet().forEach(m -> in.add(MELT + m));
            add(in, MELT + text(o, "result"));
        });
        read(OWN.resolve("casting")).forEach((name, o) ->
                add(Set.of(MELT + text(o, "material"), text(o, "mold"), "mechanica:casting_table"), text(o, "output")));
        read(OWN.resolve("heat_treatment")).forEach((name, o) -> add(Set.of(text(o, "input"), "mechanica:heat_treater"), text(o, "output")));
        read(OWN.resolve("exo_station")).forEach((name, o) -> station(o));
        read(OWN.resolve("backpack_station")).forEach((name, o) -> backpack(o));
        // o modulo shulker da estacao de montagem (etapas no codigo: BackpackStationBlockEntity.SHULKER_STAGES)
        add(Set.of("mechanica:backpack_station", "mechanica:fuel_engine", "minecraft:shulker_box", "mechanica:zenithium_plate", "mechanica:shulker_lattice",
                "mechanica:dimensional_core", "mechanica:flux_cell", "minecraft:ender_pearl", "minecraft:amethyst_shard", "minecraft:quartz"), "mechanica:shulker_storage_module");
    }

    /** Estacao de montagem da mochila: as etapas, a estacao, um motor e, para evoluir, a propria mochila. */
    private void backpack(Map<String, Object> o) {
        Set<String> in = new HashSet<>(Set.of("mechanica:backpack_station", "mechanica:fuel_engine"));
        if (((Number) o.get("from")).intValue() > 0) {
            in.add("mechanica:mechanical_backpack");
        }
        Json.list(o.get("stages")).forEach(st -> Json.list(Json.object(st).get("inputs")).forEach(i -> in.add(text(Json.object(i), "item"))));
        add(in, "mechanica:mechanical_backpack");
    }

    /** Estacao de engenharia: todas as etapas, a estacao, um motor e, para evoluir, a propria peca. */
    private void station(Map<String, Object> o) {
        Set<String> in = new HashSet<>(Set.of("mechanica:exo_station", "mechanica:fuel_engine"));
        String piece = "mechanica:exo_" + text(o, "piece");
        if (((Number) o.get("from")).intValue() > 0) {
            in.add(piece);
        }
        Json.list(o.get("stages")).forEach(st -> Json.list(Json.object(st).get("inputs")).forEach(i -> in.add(text(Json.object(i), "item"))));
        add(in, piece);
    }

    public List<Way> ways() {
        return ways;
    }

    public static boolean isMelt(String output) {
        return output.startsWith(MELT);
    }

    static Map<String, Map<String, Object>> read(Path folder) throws IOException {
        Map<String, Map<String, Object>> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String name = folder.relativize(p).toString().replace('\\', '/');
                if (name.contains("_lode.json")) {
                    continue; // jazida e exploracao, como uma mina: nao e a maquina que cria o minerio
                }
                out.put(name.substring(0, name.length() - ".json".length()), Json.object(Json.parse(Files.readString(p))));
            }
        }
        return out;
    }

    static String text(Map<String, Object> o, String key) {
        return String.valueOf(o.get(key));
    }

    private void add(Set<String> inputs, String output) {
        ways.add(new Way(Set.copyOf(inputs), output));
    }

    private void recipe(String name, Map<String, Object> o) {
        Set<String> in = new HashSet<>();
        Json.object(o.get("key")).values().forEach(v -> in.add(ingredient(v)));
        if (o.containsKey("ingredient")) {
            in.add(ingredient(o.get("ingredient")));
        }
        Way way = new Way(Set.copyOf(in), text(Json.object(o.get("result")), "id"));
        ways.add(way);
        recipes.put(name, way);
    }

    private static String ingredient(Object v) {
        Map<String, Object> o = Json.object(v);
        return o.containsKey("item") ? text(o, "item") : "#" + text(o, "tag");
    }

    /** Maquina de eixo: precisa da maquina, dos materiais e de um motor. */
    private void machine(Map<String, Object> o, Set<String> extra) {
        Set<String> in = new HashSet<>(extra);
        in.add("mechanica:" + text(o, "machine"));
        in.add("mechanica:fuel_engine");
        Json.list(o.get("inputs")).forEach(i -> in.add(text(Json.object(i), "item")));
        Json.list(o.get("outputs")).forEach(i -> add(in, text(Json.object(i), "item")));
    }

    private void machining() throws IOException {
        Map<String, Double> tools = new HashMap<>();
        read(OWN.resolve("cutting_tool")).forEach((name, o) -> tools.put(text(o, "item"), (Double) o.get("hardness")));
        Map<String, Double> hardness = new HashMap<>();
        read(OWN.resolve("material")).forEach((name, o) -> hardness.put("mechanica:" + name, (Double) Json.object(o.get("properties")).get("hardness")));
        for (Map<String, Object> o : read(OWN.resolve("machining")).values()) {
            if (!o.containsKey("material")) {
                machine(o, Set.of()); // montadora: sem ferramenta
                continue;
            }
            double needed = hardness.get(text(o, "material")) + MachiningMath.HARDNESS_MARGIN;
            tools.forEach((tool, h) -> {
                if (h >= needed) {
                    machine(o, Set.of(tool));
                }
            });
        }
    }

    /** Tudo o que da para obter sem nunca ter os itens de {@code without}. */
    Set<String> reachable(Set<String> without) {
        Set<String> have = new HashSet<>();
        for (boolean grew = true; grew; ) {
            grew = false;
            for (Way w : ways) {
                if (!without.contains(w.output()) && !have.contains(w.output()) && canMake(w, have)) {
                    have.add(w.output());
                    grew = true;
                }
            }
        }
        return have;
    }

    boolean canMake(Way w, Set<String> have) {
        return w.inputs().stream().allMatch(i -> have.contains(i) || !i.startsWith("mechanica:") && !i.startsWith(MELT));
    }
}
