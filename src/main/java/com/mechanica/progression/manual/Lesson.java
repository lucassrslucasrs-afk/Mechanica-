package com.mechanica.progression.manual;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mechanica.api.network.Axis;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Uma licao do manual, de {@code assets/<mod>/manual}. Cada passo muda a cena do anterior.
 *
 * @param icon item que a representa
 * @param items itens que ela explica
 */
public record Lesson(ResourceLocation id, int order, Item icon, Set<Item> items, List<Step> steps) {
    /** Giro do eixo (rad/s) e ritmo da ferramenta ou esteira de um bloco. */
    public record Turn(double shaft, double work) {}

    /** Correia entre duas polias. */
    public record Belt(BlockPos from, BlockPos to) {}

    /**
     * Um item que anda pela cena: entra numa maquina, sai dela, corre na esteira. Vai de {@code from} a {@code to} em
     * {@code seconds}, comecando {@code delay} depois do inicio, e repete a cada {@code period}.
     */
    public record Flow(Item item, double[] from, double[] to, double seconds, double delay, double period) {
        /** Onde esta agora, ou nulo se esta escondido. */
        public double[] at(double time) {
            double t = time - delay;
            if (t < 0.0) {
                return null;
            }
            t = period > 0.0 ? t % period : t;
            if (t > seconds) {
                return null;
            }
            double k = seconds <= 0.0 ? 1.0 : t / seconds;
            k = k * k * (3.0 - 2.0 * k); // sai e chega devagar
            return new double[] {from[0] + (to[0] - from[0]) * k, from[1] + (to[1] - from[1]) * k, from[2] + (to[2] - from[2]) * k};
        }
    }

    /**
     * @param yaw de que lado a cena e vista (graus)
     * @param mark blocos em destaque
     * @param motion movimento de {@code moved}, ou nulo
     * @param flows itens andando pela cena
     */
    public record Step(double yaw, Map<BlockPos, BlockState> add, Set<BlockPos> remove, Map<BlockPos, Turn> turn, List<BlockPos> mark, List<Belt> belts, GroupMotion motion, Set<BlockPos> moved,
            List<Flow> flows) {
        public Step(double yaw, Map<BlockPos, BlockState> add, Set<BlockPos> remove, Map<BlockPos, Turn> turn, List<BlockPos> mark, List<Belt> belts, GroupMotion motion, Set<BlockPos> moved) {
            this(yaw, add, remove, turn, mark, belts, motion, moved, List.of());
        }
    }

    /** Blocos da cena num passo. */
    public Map<BlockPos, BlockState> scene(int step) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        for (int i = 0; i <= step; i++) {
            steps.get(i).remove().forEach(out::remove);
            out.putAll(steps.get(i).add());
        }
        return out;
    }

    public String titleKey() {
        return "manual." + id.getNamespace() + "." + id.getPath();
    }

    /** @param step a partir de zero */
    public String textKey(int step) {
        return titleKey() + "." + (step + 1);
    }

    // ---------- leitura ----------

    /** @throws IllegalArgumentException ou {@link com.google.gson.JsonParseException} se algo nao existe */
    public static Lesson read(ResourceLocation id, JsonObject json) {
        Set<Item> items = new HashSet<>();
        GsonHelper.getAsJsonArray(json, "items").forEach(e -> items.add(item(e.getAsString())));
        List<Step> steps = new ArrayList<>();
        GsonHelper.getAsJsonArray(json, "steps").forEach(e -> steps.add(step(e.getAsJsonObject())));
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("Licao sem passos: " + id);
        }
        return new Lesson(id, GsonHelper.getAsInt(json, "order"), item(GsonHelper.getAsString(json, "icon")), Set.copyOf(items), List.copyOf(steps));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalArgumentException("Item desconhecido: " + id));
    }

    private static Step step(JsonObject json) {
        Map<BlockPos, BlockState> add = new LinkedHashMap<>();
        GsonHelper.getAsJsonObject(json, "add", new JsonObject()).entrySet().forEach(e -> add.put(pos(e.getKey()), state(e.getValue().getAsString())));
        Map<BlockPos, Turn> turn = new LinkedHashMap<>();
        GsonHelper.getAsJsonObject(json, "turn", new JsonObject()).entrySet().forEach(e -> {
            JsonArray pair = e.getValue().getAsJsonArray();
            turn.put(pos(e.getKey()), new Turn(pair.get(0).getAsDouble(), pair.get(1).getAsDouble()));
        });
        List<Belt> belts = new ArrayList<>();
        for (JsonElement e : array(json, "belts")) {
            belts.add(new Belt(pos(e.getAsJsonArray().get(0).getAsString()), pos(e.getAsJsonArray().get(1).getAsString())));
        }
        JsonObject motion = json.has("motion") ? GsonHelper.getAsJsonObject(json, "motion") : null;
        List<Flow> flows = new ArrayList<>();
        for (JsonElement e : array(json, "flows")) {
            JsonObject f = e.getAsJsonObject();
            double seconds = GsonHelper.getAsDouble(f, "seconds", 1.0);
            flows.add(new Flow(item(GsonHelper.getAsString(f, "item")), point(GsonHelper.getAsString(f, "from")), point(GsonHelper.getAsString(f, "to")), seconds,
                    GsonHelper.getAsDouble(f, "delay", 0.0), GsonHelper.getAsDouble(f, "period", seconds + 1.0)));
        }
        return new Step(GsonHelper.getAsDouble(json, "yaw"), add, Set.copyOf(positions(json, "remove")), turn, positions(json, "mark"), belts, motion == null ? null : motion(motion),
                motion == null ? Set.of() : Set.copyOf(positions(motion, "blocks")), List.copyOf(flows));
    }

    private static GroupMotion motion(JsonObject json) {
        JsonArray at = GsonHelper.getAsJsonArray(json, "at");
        return new GroupMotion(GroupMotion.Kind.valueOf(GsonHelper.getAsString(json, "kind").toUpperCase(Locale.ROOT)), Axis.valueOf(GsonHelper.getAsString(json, "axis").toUpperCase(Locale.ROOT)),
                at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble(), GsonHelper.getAsDouble(json, "reach"), GsonHelper.getAsDouble(json, "seconds"));
    }

    private static JsonArray array(JsonObject json, String name) {
        return GsonHelper.getAsJsonArray(json, name, new JsonArray());
    }

    private static List<BlockPos> positions(JsonObject json, String name) {
        List<BlockPos> out = new ArrayList<>();
        array(json, name).forEach(e -> out.add(pos(e.getAsString())));
        return out;
    }

    private static double[] point(String text) {
        String[] p = text.split(" ");
        if (p.length != 3) {
            throw new IllegalArgumentException("Ponto invalido: " + text);
        }
        return new double[] {Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2])};
    }

    private static BlockPos pos(String text) {
        String[] p = text.split(" ");
        if (p.length != 3) {
            throw new IllegalArgumentException("Posicao invalida: " + text);
        }
        return new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
    }

    private static BlockState state(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Bloco invalido: " + text, e);
        }
    }
}
