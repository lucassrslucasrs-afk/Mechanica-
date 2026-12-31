package com.mechanica.exoarmor.equipment;

import com.mechanica.exoarmor.modules.ExoModule;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** O modulo de armazenamento: 9 espacos dentro da peca vestida, abertos pela tecla. Os itens ficam na peca. */
public final class ExoStorage {
    private ExoStorage() {}

    public static final int SIZE = 9;

    /** A primeira peca vestida com armazenamento (peitoral, depois calcas), ou vazio. */
    static ItemStack holder(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.CHEST, EquipmentSlot.LEGS}) {
            ItemStack s = player.getItemBySlot(slot);
            if (s.getItem() instanceof ExoArmorItem && ExoStacks.parts(s).count(ExoModule.STORAGE) > 0) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public static void open(ServerPlayer player) {
        ItemStack holder = holder(player);
        if (holder.isEmpty()) {
            player.displayClientMessage(Component.translatable("exoarmor.mechanica.no_storage"), true);
            return;
        }
        Box box = new Box(player, holder);
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, box, 1), Component.translatable("exoarmor.mechanica.storage")));
    }

    /** Os espacos ligados a peca: grava nela a cada mudanca e fecha se a peca sair do corpo. */
    static final class Box extends SimpleContainer {
        private final Player player;
        private final ItemStack holder;

        Box(Player player, ItemStack holder) {
            super(SIZE);
            this.player = player;
            this.holder = holder;
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            holder.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
            for (int i = 0; i < SIZE; i++) {
                super.setItem(i, items.get(i));
            }
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (stillValid(player)) {
                holder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
            }
        }

        @Override
        public boolean stillValid(Player p) {
            return holder(player) == holder && p == player;
        }
    }
}
