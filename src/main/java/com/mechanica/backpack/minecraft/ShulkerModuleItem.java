package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackLayout;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/**
 * Modulo de armazenamento shulker: 27 espacos (1728 itens) numa malha de casco de shulker dobrada em volta de um nucleo
 * dimensional. Vai numa das 10 baias da mochila MK-V. O conteudo fica no proprio modulo: tirar o modulo leva os itens junto,
 * e nada dele entra em caixa de shulker, saco ou outra mochila.
 */
public class ShulkerModuleItem extends Item {
    public ShulkerModuleItem(Item.Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    public static NonNullList<ItemStack> contents(ItemStack module) {
        NonNullList<ItemStack> out = NonNullList.withSize(BackpackLayout.MODULE_SLOTS, ItemStack.EMPTY);
        module.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(out);
        return out;
    }

    public static boolean empty(ItemStack module) {
        return module.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().findAny().isEmpty();
    }

    /** Nao entra em caixa de shulker nem em saco: seria guardar 1728 itens dentro de um espaco. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** Pode ir dentro de um modulo (ou nos espacos da mochila): nada que guarde outros itens, a nao ser vazio. */
    public static boolean allowedInside(ItemStack s) {
        if (s.isEmpty()) {
            return true;
        }
        if (s.getItem() instanceof ShulkerModuleItem || BackpackRules.carriesBackpack(s)) {
            return false;
        }
        boolean box = s.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock;
        boolean filled = s.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().findAny().isPresent()
                || s.has(DataComponents.BUNDLE_CONTENTS) && !s.get(DataComponents.BUNDLE_CONTENTS).isEmpty();
        return !(box && filled) && !filled;
    }

    /** Peso: o modulo e 10% do que esta dentro. */
    public static double massKg(ItemStack module) {
        double kg = 0.0;
        for (ItemStack s : contents(module)) {
            if (!s.isEmpty()) {
                kg += BackpackLayout.KG_PER_FULL_STACK * Math.min(1.0, s.getCount() / (double) s.getMaxStackSize());
            }
        }
        return BackpackLayout.MODULE_KG + BackpackLayout.MODULE_WEIGHT_SHARE * kg;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int items = 0;
        int used = 0;
        for (ItemStack s : contents(stack)) {
            if (!s.isEmpty()) {
                used++;
                items += s.getCount();
            }
        }
        tooltip.add(Component.translatable("backpack.mechanica.shulker.used", used, BackpackLayout.MODULE_SLOTS, items, BackpackLayout.MODULE_ITEMS).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.shulker.where").withStyle(ChatFormatting.DARK_GRAY));
    }
}
