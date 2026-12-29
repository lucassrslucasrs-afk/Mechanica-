package com.mechanica.structures.minecraft;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mechanica.Mechanica;
import com.mechanica.structures.selection.GridPos;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

/** Chassis prontos, de {@code data/<mod>/vehicle_chassis}: um ponto de partida em blocos comuns, sem motor nem carroceria. */
final class ChassisLibrary extends SimpleJsonResourceReloadListener {
    private record Entry(int order, VehicleProject project) {}

    private static List<VehicleProject> all = List.of();

    ChassisLibrary() {
        super(new Gson(), "vehicle_chassis");
    }

    static List<VehicleProject> all() {
        return all;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Entry> found = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                SortedMap<GridPos, BlockSnapshot> blocks = new TreeMap<>();
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(json.getAsJsonObject(), "blocks").entrySet()) {
                    String[] p = e.getKey().split(" ");
                    blocks.put(new GridPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])),
                            new BlockSnapshot(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), e.getValue().getAsString(), false).blockState(), null));
                }
                found.add(new Entry(GsonHelper.getAsInt(json.getAsJsonObject(), "order", 0),
                        new VehicleProject(UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)), "chassis." + id.getNamespace() + "." + id.getPath(), null, "", ProjectRules.settle(blocks))));
            } catch (CommandSyntaxException | RuntimeException e) {
                Mechanica.LOGGER.error("[mechanica] Chassi pronto ignorado: {}", id, e);
            }
        });
        found.sort(Comparator.comparingInt(Entry::order).thenComparing(e -> e.project().name()));
        all = found.stream().map(Entry::project).toList();
    }
}
