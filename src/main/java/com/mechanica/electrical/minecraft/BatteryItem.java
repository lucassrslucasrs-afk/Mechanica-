package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.storage.BatterySpec;
import com.mechanica.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Bateria na mochila, com a carga que tinha no mundo. */
public final class BatteryItem extends BlockItem {
    private static final int BAR_PIXELS = 13;
    private static final int FULL_COLOR = 0x66E27E;
    private static final int LOW_COLOR = 0xF0741A;
    private static final double LOW = 0.25;

    private final BatterySpec spec;

    public BatteryItem(BatteryBlock block, Item.Properties properties) {
        super(block, properties);
        this.spec = block.tier().spec();
    }

    /** De 0 a 1. */
    private double charge(ItemStack stack) {
        PackedBattery packed = stack.get(ModDataComponents.BATTERY.get());
        return packed == null ? 0.0 : packed.charge(spec);
    }

    /** Barras acesas na frente dela. */
    public static int bars(ItemStack stack) {
        return stack.getItem() instanceof BatteryItem item ? BatteryBlock.bars(item.charge(stack)) : 0;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(ModDataComponents.BATTERY.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(BAR_PIXELS * charge(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return charge(stack) <= LOW ? LOW_COLOR : FULL_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        PackedBattery packed = stack.get(ModDataComponents.BATTERY.get());
        double health = packed == null ? 1.0 : packed.health();
        lines.add(Component.translatable("electric.mechanica.battery.item", Meter.number("%.0f", 100.0 * charge(stack)),
                megajoules(packed == null ? 0.0 : packed.joulesIn(spec)), megajoules(spec.capacityJoules() * health)).withStyle(ChatFormatting.GRAY));
        if (health < 0.995) {
            lines.add(Component.translatable("electric.mechanica.battery.item.health", Meter.number("%.0f", 100.0 * health)).withStyle(ChatFormatting.GRAY));
        }
    }

    private static String megajoules(double joules) {
        return Meter.number("%.2f", joules / 1.0e6);
    }
}
