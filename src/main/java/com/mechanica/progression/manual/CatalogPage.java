package com.mechanica.progression.manual;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;

/**
 * Uma pagina do catalogo, de {@code assets/<mod>/catalog}: um item, a etapa da evolucao em que ele aparece, e os passos que o mostram
 * sozinho e montado em exemplos.
 *
 * @param stage de 1 a {@link #STAGES}
 */
public record CatalogPage(ResourceLocation id, int stage, Item item, Lesson lesson) {
    public static final int STAGES = 8;

    public String textKey(int step) {
        return "catalog." + id.getNamespace() + "." + id.getPath() + "." + (step + 1);
    }

    /** @throws IllegalArgumentException ou {@link com.google.gson.JsonParseException} se algo nao existe */
    public static CatalogPage read(ResourceLocation id, JsonObject json) {
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(GsonHelper.getAsString(json, "item"))).orElseThrow(() -> new IllegalArgumentException("Item desconhecido em " + id));
        int stage = GsonHelper.getAsInt(json, "stage");
        if (stage < 1 || stage > STAGES) {
            throw new IllegalArgumentException("Etapa invalida em " + id + ": " + stage);
        }
        return new CatalogPage(id, stage, item, Lesson.read(id, json));
    }
}
