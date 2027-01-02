package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.energy.BackpackCell;
import com.mechanica.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Bateria da mochila. A carga e o numero de serie ficam no item: tirar ou trocar a bateria nao perde nada. A principal vai no
 * compartimento de energia; outras nos espacos de melhoria viram baterias extras. A auxiliar e um modulo de melhoria com
 * celula propria.
 */
public class BackpackBatteryItem extends Item implements BackpackPart {
    private final BackpackCell cell;

    public BackpackBatteryItem(BackpackCell cell, Item.Properties properties) {
        super(properties.stacksTo(1));
        this.cell = cell;
    }

    public BackpackCell cell() {
        return cell;
    }

    @Override
    public int minGeneration() {
        return cell.minGeneration();
    }

    @Override
    public boolean unique() {
        return cell.auxiliary();
    }

    public static BackpackCodecs.Cell state(ItemStack s) {
        return s.getOrDefault(ModDataComponents.BACKPACK_CELL.get(), BackpackCodecs.Cell.EMPTY);
    }

    /** Da um numero de serie a bateria que ainda nao tem (no servidor). */
    public static void identify(ItemStack s, net.minecraft.util.RandomSource random) {
        BackpackCodecs.Cell c = state(s);
        if (c.serial() == 0L) {
            long id = random.nextLong();
            s.set(ModDataComponents.BACKPACK_CELL.get(), new BackpackCodecs.Cell(c.charge(), id == 0L ? 1L : id));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && state(stack).serial() == 0L) {
            identify(stack, level.random);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (float) (state(stack).charge() / cell.capacity()));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) (state(stack).charge() / cell.capacity()) / 3.0F, 0.9F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BackpackCodecs.Cell c = state(stack);
        tooltip.add(Component.translatable("backpack.mechanica.cell.charge", kj(c.charge()), kj(cell.capacity()),
                Math.round(100.0 * c.charge() / cell.capacity())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.cell.rates", Math.round(cell.maxOutput()), Math.round(cell.maxCharge()),
                Math.round(cell.efficiency() * 100), cell.massKg()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("backpack.mechanica.cell.serial", c.serial() == 0L ? "—" : c.label()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable(cell.auxiliary() ? "backpack.mechanica.cell.where_aux" : "backpack.mechanica.cell.where",
                "MK-" + roman(cell.minGeneration())).withStyle(ChatFormatting.DARK_GRAY));
    }

    static String kj(double joules) {
        return joules >= 1.0e6 ? String.format(java.util.Locale.ROOT, "%.2f MJ", joules / 1.0e6) : Math.round(joules / 1000.0) + " kJ";
    }

    static String roman(int n) {
        return com.mechanica.backpack.BackpackGeneration.of(n).label().substring(3);
    }
}
