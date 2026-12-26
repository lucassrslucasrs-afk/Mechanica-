package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.Spring;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Mola para encaixar numa suspensao. */
public final class SpringItem extends WornItem {
    private final Spring spring;

    public SpringItem(Spring spring, Item.Properties properties) {
        super(properties);
        this.spring = spring;
    }

    public Spring spring() {
        return spring;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.spring.fit." + spring.fit().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.DARK_GREEN));
        lines.add(Component.translatable("vehicle.mechanica.spring.limits", String.format(Locale.ROOT, "%.1f", spring.capacityKg() / 1000.0), Math.round(100.0 * spring.travel())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.spring.stiffness", Math.round(spring.stiffness() / 1000.0)).withStyle(ChatFormatting.GRAY));
    }
}
