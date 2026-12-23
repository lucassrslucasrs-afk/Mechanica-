package com.mechanica.industrial.minecraft;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Vista de um inventario para funis: poem na entrada e tiram so da saida.
 *
 * @param firstOutput primeiro compartimento de saida; os anteriores sao de entrada
 * @param endOutput fim das saidas; os seguintes (ferramenta) nao saem por funil
 */
record InputOutputHandler(IItemHandler inner, int firstOutput, int endOutput) implements IItemHandler {
    @Override
    public int getSlots() {
        return inner.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inner.getStackInSlot(slot);
    }

    /** O inventario ja recusa itens nos compartimentos de saida. */
    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return inner.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return slot < firstOutput || slot >= endOutput ? ItemStack.EMPTY : inner.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return inner.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return inner.isItemValid(slot, stack);
    }
}
