package com.mechanica.structures.minecraft;

import com.mechanica.physics.collision.Terrain;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.vehicle.Tire;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Pneu para encaixar numa roda. O desgaste dele e a durabilidade do item. */
public final class TireItem extends Item {
    private static final int DURABILITY = 1000;
    /** Terrenos em que ele quase alcanca a melhor aderencia dele contam como bons. */
    private static final double GOOD = 0.93;

    private final Tire tire;

    public TireItem(Tire tire, Item.Properties properties) {
        super(properties.durability(DURABILITY));
        this.tire = tire;
    }

    public Tire tire() {
        return tire;
    }

    /** @param wear de 0 a 1 */
    static ItemStack stack(Tire tire, double wear) {
        ItemStack out = new ItemStack(ModItems.TIRES.get(tire).get());
        out.setDamageValue((int) Math.min(DURABILITY - 1, Math.round(DURABILITY * wear)));
        return out;
    }

    static double wear(ItemStack stack) {
        return (double) stack.getDamageValue() / DURABILITY;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return material.is(ModItems.RUBBER.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("vehicle.mechanica.tire.size", tire.diameter(), String.format(Locale.ROOT, "%.1f", tire.width())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.tire.limits", String.format(Locale.ROOT, "%.1f", tire.capacityTons()), Math.round(3.6 * tire.topSpeed())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("vehicle.mechanica.tire.good", grounds(tire)).withStyle(ChatFormatting.DARK_GREEN));
    }

    /** Os terrenos em que ele agarra melhor, do melhor para o pior. */
    private static Component grounds(Tire tire) {
        double best = Arrays.stream(Terrain.values()).mapToDouble(tire::grip).max().orElse(0.0);
        MutableComponent out = Component.empty();
        Arrays.stream(Terrain.values()).filter(t -> tire.grip(t) >= GOOD * best).sorted(Comparator.comparingDouble(t -> -tire.grip(t)))
                .forEach(t -> out.append(out.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("vehicle.mechanica.terrain." + t.name().toLowerCase(Locale.ROOT))));
        return out;
    }
}
