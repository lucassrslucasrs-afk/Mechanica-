package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.Tire;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Esteira para encaixar numa fila de rodas dela. */
public final class TrackItem extends WornItem {
    private final Tire belt;

    public TrackItem(Tire belt, Item.Properties properties) {
        super(properties);
        this.belt = belt;
    }

    public Tire belt() {
        return belt;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return material.is(ModItems.TRACK_LINK.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.track.size", String.format(Locale.ROOT, "%.1f", belt.width()), belt.diameter() == 1 ? "1" : "1,5").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.track.limits", String.format(Locale.ROOT, "%.0f", belt.capacityTons()), Math.round(3.6 * belt.topSpeed())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.tire.good", TireItem.grounds(belt)).withStyle(ChatFormatting.DARK_GREEN));
        lines.add(Component.translatable("vehicle.mechanica.track.fit", TrackBlock.LONGEST).withStyle(ChatFormatting.DARK_GRAY));
    }
}
