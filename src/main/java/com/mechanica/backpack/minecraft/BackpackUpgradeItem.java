package com.mechanica.backpack.minecraft;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Melhoria eletrica da mochila (lanterna, magnetizador). Uma de cada; pede o sistema eletrico da MK-II. */
public class BackpackUpgradeItem extends Item implements BackpackPart {
    public enum Kind { LANTERN, MAGNET }

    private final Kind kind;

    public BackpackUpgradeItem(Kind kind, Item.Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public int minGeneration() {
        return 2;
    }

    @Override
    public boolean unique() {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("backpack.mechanica.upgrade." + kind.name().toLowerCase(java.util.Locale.ROOT) + ".tip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.upgrade.where").withStyle(ChatFormatting.DARK_GRAY));
    }
}
