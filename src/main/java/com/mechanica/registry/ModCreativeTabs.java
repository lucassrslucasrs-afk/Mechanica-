package com.mechanica.registry;

import com.mechanica.core.MechanicaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
                    // Icone provisorio vanilla ate existir um item proprio.
                    .icon(() -> new ItemStack(Items.IRON_INGOT))
                    .displayItems((parameters, output) ->
                            ModItems.REGISTER.getEntries().forEach(holder -> output.accept(holder.get())))
                    .build());
}
