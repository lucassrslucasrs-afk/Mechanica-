package com.mechanica.world.delivery;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Pedidos em palavras. */
public final class ContractText {
    private static final String KEY = "delivery.mechanica.";
    private static final String[] WINDS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private ContractText() {}

    public static Item item(Contract c) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.item()));
    }

    /** O que levar e quanto pesa. */
    public static Component cargo(Contract c) {
        Component name = item(c).getDescription();
        return c.kind() == Contract.Kind.LODE ? Component.translatable(KEY + "lodes", c.crates(), name, Math.round(c.massKg()))
                : Component.translatable(KEY + "crates", c.crates(), c.perCrate(), name, Math.round(c.massKg()));
    }

    /** O que levar, sem o peso; com entregas feitas, "1/4". */
    public static Component goods(Contract c, int delivered) {
        String count = delivered == 0 ? String.valueOf(c.crates()) : delivered + "/" + c.crates();
        Component name = item(c).getDescription();
        return c.kind() == Contract.Kind.LODE ? Component.translatable(KEY + "row.lodes", count, name) : Component.translatable(KEY + "row.crates", count, c.perCrate(), name);
    }

    /** Para que lado e a que distancia, a partir de um ponto. */
    public static Component where(Contract c, double fromX, double fromZ) {
        return place(c.x(), c.z(), fromX, fromZ);
    }

    public static Component place(int x, int z, double fromX, double fromZ) {
        return direction(x - fromX, z - fromZ).append(Component.literal(" (x " + x + ", z " + z + ")"));
    }

    private static MutableComponent direction(double dx, double dz) {
        int wind = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45.0), WINDS.length); // norte = -Z
        return Component.translatable(KEY + "distance", Math.round(Math.hypot(dx, dz)), Component.translatable(KEY + "wind." + WINDS[wind]));
    }
}
