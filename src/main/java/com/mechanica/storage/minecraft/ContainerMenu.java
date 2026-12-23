package com.mechanica.storage.minecraft;

import com.mechanica.world.access.AccessControl;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Lado do servidor da janela do contêiner. O cliente abre a janela de bau duplo do proprio jogo, com os mesmos
 * compartimentos; a diferenca e que aqui o contêiner pode recusar um item.
 */
final class ContainerMenu extends AbstractContainerMenu {
    private static final int COLUMNS = 9;
    private static final int PLAYER_ROWS = 3;

    private final ContainerBlockEntity container;

    ContainerMenu(int id, Inventory inventory, ContainerBlockEntity container) {
        super(MenuType.GENERIC_9x6, id);
        this.container = container;
        for (int i = 0; i < ContainerBlockEntity.SLOTS; i++) {
            addSlot(new SlotItemHandler(container.items(), i, 0, 0)); // a posicao so importa no cliente
        }
        for (int i = 0; i < PLAYER_ROWS * COLUMNS; i++) {
            addSlot(new Slot(inventory, COLUMNS + i, 0, 0));
        }
        for (int i = 0; i < COLUMNS; i++) {
            addSlot(new Slot(inventory, i, 0, 0));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < ContainerBlockEntity.SLOTS
                ? moveItemStackTo(stack, ContainerBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, ContainerBlockEntity.SLOTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        container.contentsChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(container, player) && AccessControl.allowed(player, container);
    }
}
