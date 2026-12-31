package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Aba criativa do Mechanica. Lista automaticamente todos os itens de {@link ModItems}. */
public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static final DeferredRegister<CreativeModeTab> REGISTER =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MechanicaConstants.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MechanicaConstants.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.FUEL_ENGINE.get()))
                    .displayItems((parameters, output) ->
                            ModItems.REGISTER.getEntries().stream().filter(h -> !DECO.contains(h.getId().getPath())).forEach(holder -> output.accept(holder.get())))
                    .build());

    private static final java.util.Set<String> DECO = com.mechanica.decoration.DecoBlocks.GROUPS.keySet();

    /** Decoracao: construcao, fabrica e motor, veiculo e fazenda, nessa ordem. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECORATION = REGISTER.register("deco",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MechanicaConstants.MOD_ID + ".deco"))
                    .icon(() -> new ItemStack(com.mechanica.decoration.DecoBlocks.HAZARD_STRIPES.get()))
                    .withTabsBefore(MAIN.getKey())
                    .displayItems((parameters, output) -> {
                        for (String group : java.util.List.of("build", "factory", "vehicle", "farm")) {
                            com.mechanica.decoration.DecoBlocks.items().stream()
                                    .filter(i -> group.equals(com.mechanica.decoration.DecoBlocks.GROUPS.get(i.getId().getPath())))
                                    .forEach(i -> output.accept(i.get()));
                        }
                    })
                    .build());
}
