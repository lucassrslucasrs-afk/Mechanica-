package com.mechanica.client.manual;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mechanica.Mechanica;
import com.mechanica.progression.manual.CatalogPage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;

/** Paginas do catalogo, de {@code assets/<mod>/catalog}: uma por item, na ordem em que o jogo os libera. */
public final class CatalogLibrary extends SimpleJsonResourceReloadListener {
    private static List<CatalogPage> pages = List.of();

    public CatalogLibrary() {
        super(new Gson(), "catalog");
    }

    public static List<CatalogPage> pages() {
        return pages;
    }

    static CatalogPage about(Item item) {
        return pages.stream().filter(p -> p.item() == item).findFirst().orElse(null);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<CatalogPage> found = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                found.add(CatalogPage.read(id, json.getAsJsonObject()));
            } catch (IllegalArgumentException | IllegalStateException | JsonParseException e) {
                Mechanica.LOGGER.error("[mechanica] Pagina do catalogo ignorada: {}", id, e);
            }
        });
        found.sort(Comparator.comparingInt(CatalogPage::stage).thenComparingInt(p -> p.lesson().order()).thenComparing(CatalogPage::id));
        pages = List.copyOf(found);
    }
}
