package com.mechanica.client.manual;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mechanica.Mechanica;
import com.mechanica.progression.manual.Lesson;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;

/** Licoes carregadas; um pacote de recursos pode mudar ou acrescentar outras. */
public final class ManualLibrary extends SimpleJsonResourceReloadListener {
    private static List<Lesson> lessons = List.of();

    public ManualLibrary() {
        super(new Gson(), "manual");
    }

    public static List<Lesson> lessons() {
        return lessons;
    }

    /** A licao que explica um item, ou nulo. */
    static Lesson about(Item item) {
        return lessons.stream().filter(l -> l.items().contains(item)).findFirst().orElse(null);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Lesson> found = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                found.add(Lesson.read(id, json.getAsJsonObject()));
            } catch (IllegalArgumentException | IllegalStateException | JsonParseException e) {
                Mechanica.LOGGER.error("[mechanica] Licao do manual ignorada: {}", id, e);
            }
        });
        found.sort(Comparator.comparingInt(Lesson::order).thenComparing(Lesson::id));
        lessons = List.copyOf(found);
    }
}
