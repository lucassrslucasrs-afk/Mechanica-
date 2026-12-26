package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.Damper;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Amortecedor para encaixar numa suspensao. */
public final class DamperItem extends WornItem {
    private final Damper damper;

    public DamperItem(Damper damper, Item.Properties properties) {
        super(properties);
        this.damper = damper;
    }

    public Damper damper() {
        return damper;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.damper.limits", Math.round(100.0 * damper.ratio()), String.format(Locale.ROOT, "%.1f", damper.ratedKg() / 1000.0)).withStyle(ChatFormatting.GRAY));
        if (damper == Damper.ADJUSTABLE) {
            lines.add(Component.translatable("vehicle.mechanica.damper.adjust").withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
