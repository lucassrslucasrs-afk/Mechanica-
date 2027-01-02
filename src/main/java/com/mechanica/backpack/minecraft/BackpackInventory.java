package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Os espacos da mochila montada, abertos no servidor. Comeca com uma copia do que esta gravado no peitoral e grava de volta a
 * cada mudanca, mas so enquanto o mesmo peitoral, com a mesma mochila, continua vestido: se ele sair do corpo a tela fecha e
 * nada mais e gravado, entao nao ha como tirar itens de uma copia velha.
 */
public final class BackpackInventory extends SimpleContainer {
    private final Player player;
    private final ItemStack holder;
    private final BackpackData opened;

    public BackpackInventory(Player player, ItemStack holder) {
        super(BackpackLayout.SIZE);
        this.player = player;
        this.holder = holder;
        this.opened = holder.get(ModDataComponents.BACKPACK.get());
        var items = opened.items();
        for (int i = 0; i < BackpackLayout.SIZE; i++) {
            super.setItem(i, items.get(i));
        }
    }

    public ItemStack holder() {
        return holder;
    }

    public BackpackData data() {
        return opened;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (stillValid(player)) {
            BackpackData now = holder.get(ModDataComponents.BACKPACK.get());
            holder.set(ModDataComponents.BACKPACK.get(), now.withItems(getItems()));
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return p == player && player.isAlive() && BackpackEquipment.worn(player) == holder;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return BackpackRules.accepts(slot, stack, holder.getOrDefault(ModDataComponents.BACKPACK.get(), opened).gen());
    }
}
