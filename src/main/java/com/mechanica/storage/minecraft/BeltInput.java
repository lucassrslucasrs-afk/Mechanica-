package com.mechanica.storage.minecraft;

import com.mechanica.storage.transport.Side;
import com.mechanica.storage.transport.TransportPhysics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Um lado de um transportador visto por funis: recebe um pacote por vez, e por baixo deixa tirar. */
record BeltInput(TransportBlockEntity belt, Side side) implements IItemHandler {
    @Override
    public int getSlots() {
        return 1;
    }

    /** So por baixo, para que quem empurra de lado nao confunda o que passa com um inventario. */
    @Override
    public ItemStack getStackInSlot(int slot) {
        return side == Side.BELOW ? belt.firstParcel() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack.isEmpty() ? stack : belt.receive(stack, null, side, 0.0, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return side == Side.BELOW && amount > 0 ? belt.withdraw(amount, simulate) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return TransportPhysics.PARCEL_ITEMS;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}
