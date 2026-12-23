package com.mechanica.client.materials;

import com.mechanica.client.ClientConfig;
import com.mechanica.core.MechanicaConstants;
import com.mechanica.materials.MaterialRole;
import com.mechanica.registry.Ids;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Mostra na dica de cada item de fabricacao o papel dele e para que serve. */
public final class MaterialTooltips {
    private MaterialTooltips() {}

    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(MechanicaConstants.MOD_ID)) {
            return; // um datapack pode por itens de outros mods nas tags, mas nao temos texto para eles
        }
        for (MaterialRole role : MaterialRole.values()) {
            if (stack.is(TagKey.create(Registries.ITEM, Ids.id(role.tagPath())))) {
                event.getToolTip().add(Component.translatable("material.mechanica.role." + role.id()).withStyle(ChatFormatting.GOLD));
                if (ClientConfig.DETAILED_TOOLTIPS.getAsBoolean()) {
                    event.getToolTip().add(Component.translatable("material.mechanica.use." + id.getPath()).withStyle(ChatFormatting.GRAY));
                }
                return;
            }
        }
    }
}
