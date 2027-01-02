package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * O que cada espaco aceita. Os compartimentos seguem as tags {@code mechanica:backpack/<compartimento>} (pacotes de dados podem
 * ampliar) e mais uma regra natural: combustivel e o que queima, agua e o que guarda fluido, energia e o que guarda energia,
 * ferramenta e o que tem durabilidade. Nenhum espaco aceita outra mochila, solta ou montada num peitoral.
 */
public final class BackpackRules {
    private BackpackRules() {}

    public static final TagKey<Item> UPGRADES = tag("upgrades");

    public static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Ids.id("backpack/" + name));
    }

    /** Leva uma mochila dentro (a mochila solta ou um peitoral com ela montada). */
    public static boolean carriesBackpack(ItemStack s) {
        return s.getItem() instanceof BackpackItem || s.has(ModDataComponents.BACKPACK.get());
    }

    public static boolean accepts(int slot, ItemStack s, BackpackGeneration gen) {
        if (s.isEmpty()) {
            return true;
        }
        if (carriesBackpack(s) || !ShulkerModuleItem.allowedInside(s)) {
            return false; // nada de mochila, modulo shulker ou caixa cheia dentro da mochila: o espaco extra vem das baias
        }
        return switch (BackpackLayout.kind(slot)) {
            case MAIN -> true;
            case SIDE -> BackpackLayout.compartment(slot) == BackpackLayout.Compartment.ENERGY ? mainBattery(s, gen) : fits(BackpackLayout.compartment(slot), s);
            case UPGRADE -> BackpackLayout.unlocked(slot, gen) && (s.getItem() instanceof BackpackPart p ? p.minGeneration() <= gen.level() : s.is(UPGRADES));
        };
    }

    /** A bateria principal: uma bateria da mochila (nao a auxiliar) que o controlador desta geracao aguenta. */
    public static boolean mainBattery(ItemStack s, BackpackGeneration gen) {
        return s.getItem() instanceof BackpackBatteryItem b && !b.cell().auxiliary() && b.minGeneration() <= gen.level() || s.is(tag("energy"));
    }

    /** Ja existe um igual nos espacos de melhoria (para os que sao um por mochila). */
    public static boolean duplicate(net.minecraft.world.Container c, int slot, ItemStack s) {
        if (!(s.getItem() instanceof BackpackPart p) || !p.unique()) {
            return false;
        }
        for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
            // um item unico de cada, e um so modulo de propulsao de qualquer tipo
            if (i != slot && (c.getItem(i).is(s.getItem()) || s.getItem() instanceof BackpackPropulsionItem && c.getItem(i).getItem() instanceof BackpackPropulsionItem)) {
                return true;
            }
        }
        return false;
    }

    public static boolean fits(BackpackLayout.Compartment c, ItemStack s) {
        if (s.is(tag(c.id()))) {
            return true;
        }
        return switch (c) {
            case FUEL -> s.getBurnTime(RecipeType.SMELTING) > 0;
            case WATER -> s.getCapability(Capabilities.FluidHandler.ITEM) != null;
            case ENERGY -> s.getItem() instanceof BackpackBatteryItem b && !b.cell().auxiliary();
            case TOOLS -> s.isDamageableItem() && s.getMaxStackSize() == 1;
            case SPARES -> false;
        };
    }
}
