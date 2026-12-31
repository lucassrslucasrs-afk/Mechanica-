package com.mechanica.exoarmor.equipment;

import com.mechanica.electrical.minecraft.PackedBattery;
import com.mechanica.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A bateria quantica fora do peitoral: guarda a carga no item, como as baterias do mod. */
public class ExoQuantumCellItem extends Item {
    public ExoQuantumCellItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PackedBattery c = stack.get(ModDataComponents.BATTERY.get());
        double kj = c == null ? 0.0 : c.joules() / 1000.0;
        tooltip.add(Component.translatable("exoarmor.mechanica.quantum", Math.round(kj)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("exoarmor.mechanica.quantum_hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(ModDataComponents.BATTERY.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        PackedBattery c = stack.get(ModDataComponents.BATTERY.get());
        double cap = com.mechanica.electrical.storage.BatteryTier.INDUSTRIAL.spec().capacityJoules();
        return c == null ? 0 : (int) Math.round(13.0 * Math.min(1.0, c.joules() / cap));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x8F6CFF;
    }
}
