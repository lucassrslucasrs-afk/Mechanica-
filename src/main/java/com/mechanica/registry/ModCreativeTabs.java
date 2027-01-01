package com.mechanica.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mechanica.core.MechanicaConstants;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Abas do modo criativo, na ordem do catalogo: forca e maquinas, energia e automacao, veiculos, agua e ar, exoarmadura e
 * decoracao. A lista vem de assets/mechanica/creative_tabs.json, gerada pelo catalogo (tools/manual/catalog.py), entao quem
 * aprende pelo catalogo acha as coisas no mesmo lugar. Item sem lugar na lista cai no fim da primeira aba.
 */
public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static final DeferredRegister<CreativeModeTab> REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MechanicaConstants.MOD_ID);

    private record Tab(String icon, List<String> items) {}

    private static final Map<String, Tab> ORDER = read();

    private static Map<String, Tab> read() {
        Map<String, Tab> out = new LinkedHashMap<>();
        try (InputStream in = ModCreativeTabs.class.getResourceAsStream("/assets/" + MechanicaConstants.MOD_ID + "/creative_tabs.json")) {
            if (in == null) {
                return out;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            root.getAsJsonArray("tabs").forEach(e -> {
                JsonObject t = e.getAsJsonObject();
                List<String> items = new ArrayList<>();
                t.getAsJsonArray("items").forEach(i -> items.add(i.getAsString()));
                out.put(t.get("id").getAsString(), new Tab(t.get("icon").getAsString(), items));
            });
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Mechanica: ordem das abas ilegivel, tudo numa aba so", e);
        }
        return out;
    }

    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
    }

    /** Tudo o que esta listado em alguma aba, e a decoracao. */
    private static Set<String> listed() {
        Set<String> out = new HashSet<>();
        ORDER.values().forEach(t -> out.addAll(t.items()));
        return out;
    }

    private static DeferredHolder<CreativeModeTab, CreativeModeTab> tab(String id, String icon, DeferredHolder<CreativeModeTab, CreativeModeTab> before, boolean first) {
        return REGISTER.register(id, () -> {
            CreativeModeTab.Builder b = CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MechanicaConstants.MOD_ID + (first ? "" : "." + id)))
                    .icon(() -> new ItemStack(item(icon)))
                    .displayItems((parameters, output) -> {
                        Tab t = ORDER.get(id.equals("main") ? "power" : id);
                        if (t != null) {
                            t.items().stream().map(ModCreativeTabs::item).filter(i -> i != Items.AIR).forEach(output::accept);
                        }
                        if (first) { // o que ficou sem lugar
                            Set<String> listed = listed();
                            ModItems.REGISTER.getEntries().stream()
                                    .filter(h -> !listed.contains(h.getId().toString()) && !com.mechanica.decoration.DecoBlocks.GROUPS.containsKey(h.getId().getPath()))
                                    .forEach(h -> output.accept(h.get()));
                        }
                    });
            if (before != null) {
                b.withTabsBefore(before.getKey());
            }
            return b.build();
        });
    }

    /** Forca e maquinas (o nome "main" fica, para quem ja tinha a aba marcada). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = tab("main", "mechanica:water_wheel", null, true);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ENERGY = tab("energy", "mechanica:generator", MAIN, false);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VEHICLES = tab("vehicles", "mechanica:cockpit", ENERGY, false);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FLIGHT = tab("flight", "mechanica:propeller", VEHICLES, false);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXOARMOR = tab("exoarmor", "mechanica:exo_chestplate", FLIGHT, false);

    /** Decoracao: construcao, fabrica e motor, veiculo e fazenda, nessa ordem. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECORATION = REGISTER.register("deco",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MechanicaConstants.MOD_ID + ".deco"))
                    .icon(() -> new ItemStack(com.mechanica.decoration.DecoBlocks.HAZARD_STRIPES.get()))
                    .withTabsBefore(EXOARMOR.getKey())
                    .displayItems((parameters, output) -> {
                        for (String group : List.of("build", "factory", "vehicle", "farm")) {
                            com.mechanica.decoration.DecoBlocks.items().stream()
                                    .filter(i -> group.equals(com.mechanica.decoration.DecoBlocks.GROUPS.get(i.getId().getPath())))
                                    .forEach(i -> output.accept(i.get()));
                        }
                    })
                    .build());
}
