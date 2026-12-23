package com.mechanica.industrial.minecraft;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Conta de produtos em copias dos compartimentos: primeiro se confere se tudo cabe, depois se guarda. */
final class OutputSlots {
    private OutputSlots() {}

    static ItemStack[] copy(IItemHandler items, int first, int count) {
        ItemStack[] out = new ItemStack[count];
        for (int i = 0; i < count; i++) {
            out[i] = items.getStackInSlot(first + i).copy();
        }
        return out;
    }

    /** Guarda em {@code out}, juntando com pilhas iguais; falso se nao coube tudo. */
    static boolean store(ItemStack[] out, ItemStack stack) {
        for (int pass = 0; pass < 2; pass++) { // primeiro completa pilhas, depois ocupa vazios
            for (int i = 0; i < out.length && !stack.isEmpty(); i++) {
                if (out[i].isEmpty() && pass == 1) {
                    out[i] = stack.split(stack.getMaxStackSize());
                } else if (!out[i].isEmpty() && ItemStack.isSameItemSameComponents(out[i], stack)) {
                    int moved = Math.min(stack.getCount(), out[i].getMaxStackSize() - out[i].getCount());
                    out[i].grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        return stack.isEmpty();
    }
}
