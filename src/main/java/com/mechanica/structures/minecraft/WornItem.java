package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Peca de roda: o desgaste dela e a durabilidade do item, e ela nunca some da mao. */
public abstract class WornItem extends Item {
    private static final int DURABILITY = 1000;

    protected WornItem(Item.Properties properties) {
        super(properties.durability(DURABILITY));
    }

    /** @param wear de 0 a 1 */
    static ItemStack stack(Item item, double wear) {
        ItemStack out = new ItemStack(item);
        out.setDamageValue((int) Math.min(DURABILITY - 1, Math.round(DURABILITY * wear)));
        return out;
    }

    static double wear(ItemStack stack) {
        return (double) stack.getDamageValue() / DURABILITY;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return material.is(ModItems.STEEL_INGOT.get());
    }
}
