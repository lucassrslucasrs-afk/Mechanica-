package com.mechanica.structures.minecraft;

import com.mechanica.structures.vehicle.Brake;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Freio para encaixar em qualquer roda. */
public final class BrakeItem extends WornItem {
    private final Brake brake;

    public BrakeItem(Brake brake, Item.Properties properties) {
        super(properties);
        this.brake = brake;
    }

    public Brake brake() {
        return brake;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.brake." + brake.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.DARK_GREEN));
        lines.add(Component.translatable("vehicle.mechanica.brake.limits", String.format(Locale.ROOT, "%.0f", brake.ratedKg() / 1000.0), Math.round(brake.fadesAt())).withStyle(ChatFormatting.GRAY));
    }
}
