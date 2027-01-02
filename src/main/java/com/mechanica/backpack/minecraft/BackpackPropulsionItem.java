package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.propulsion.PropulsionKind;
import com.mechanica.backpack.propulsion.SteamBoiler;
import com.mechanica.registry.ModDataComponents;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Modulo de propulsao da mochila: vai num espaco de melhoria; so um modulo de propulsao por mochila. */
public class BackpackPropulsionItem extends Item implements BackpackPart {
    private final PropulsionKind kind;

    public BackpackPropulsionItem(PropulsionKind kind, Item.Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    public PropulsionKind kind() {
        return kind;
    }

    @Override
    public int minGeneration() {
        return kind.minGeneration();
    }

    @Override
    public boolean unique() {
        return true;
    }

    public static BackpackModuleData data(ItemStack s) {
        return s.getOrDefault(ModDataComponents.BACKPACK_MODULE.get(), BackpackModuleData.NEW);
    }

    /** Peso com o que esta dentro (agua, combustivel). */
    public double massKg(ItemStack s) {
        BackpackModuleData d = data(s);
        return kind.massKg() + d.state().water() + d.state().tankKg();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = kind.name().toLowerCase(Locale.ROOT);
        tooltip.add(Component.translatable("backpack.mechanica.module." + id + ".tip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.module.stats", Math.round(kind.maxThrust()), Math.round(kind.massKg()),
                "MK-" + BackpackBatteryItem.roman(kind.minGeneration())).withStyle(ChatFormatting.GRAY));
        BackpackModuleData d = data(stack);
        if (kind == PropulsionKind.STEAM) {
            tooltip.add(Component.translatable("backpack.mechanica.module.steam.state", String.format(Locale.ROOT, "%.1f", d.state().water()),
                    String.format(Locale.ROOT, "%.1f", SteamBoiler.bar(d.state().boilerK())), Math.round(d.state().boilerK() - 273.15)).withStyle(ChatFormatting.DARK_GRAY));
        } else if (kind != PropulsionKind.ELECTRIC) {
            tooltip.add(Component.translatable("backpack.mechanica.module.fuel.state", String.format(Locale.ROOT, "%.2f", d.state().tankKg()),
                    Math.round(d.state().engineK() - 273.15)).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("backpack.mechanica.module.where").withStyle(ChatFormatting.DARK_GRAY));
    }
}
