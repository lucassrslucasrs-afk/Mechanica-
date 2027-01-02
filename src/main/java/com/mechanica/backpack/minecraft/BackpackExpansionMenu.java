package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackLayout;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.registry.ModMenus;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Interface de expansao: as 10 baias de modulo shulker em cima e, no meio, os 27 espacos do modulo escolhido. Os itens ficam
 * no modulo, que fica na baia, que fica na mochila, e tudo e gravado a cada mudanca enquanto o mesmo peitoral continua vestido.
 */
public final class BackpackExpansionMenu extends AbstractContainerMenu {
    public static final int WIDTH = 198;
    public static final int HEIGHT = 216;
    public static final int BAY_Y = 18;
    public static final int VIEW_Y = 50;
    public static final int INV_Y = 134;
    /** Botao que volta para a mochila. */
    public static final int BACK = 100;

    private final Container bays;
    private final Container view;
    private final DataSlot page;
    private final DataSlot gen;

    /** No servidor. */
    public BackpackExpansionMenu(int id, Inventory inv, Bays bays) {
        this(id, inv, bays, DataSlot.standalone(), DataSlot.standalone());
        this.gen.set(bays.generation());
    }

    public BackpackExpansionMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(BackpackLayout.BAYS), DataSlot.standalone(), DataSlot.standalone());
    }

    private BackpackExpansionMenu(int id, Inventory inv, Container bays, DataSlot page, DataSlot gen) {
        super(ModMenus.BACKPACK_EXPANSION.get(), id);
        this.bays = bays;
        this.page = page;
        this.gen = gen;
        this.view = bays instanceof Bays b ? new View(b, page) : new SimpleContainer(BackpackLayout.MODULE_SLOTS);
        addDataSlot(page);
        addDataSlot(gen);
        for (int i = 0; i < BackpackLayout.BAYS; i++) {
            addSlot(new Slot(bays, i, 10 + i * 18, BAY_Y) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return s.getItem() instanceof ShulkerModuleItem && gen.get() >= BackpackLayout.BAY_GENERATION;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int i = 0; i < BackpackLayout.MODULE_SLOTS; i++) {
            addSlot(new Slot(view, i, 19 + (i % 9) * 18, VIEW_Y + (i / 9) * 18) {
                @Override
                public boolean mayPlace(ItemStack s) {
                    return isActive() && ShulkerModuleItem.allowedInside(s);
                }

                @Override
                public boolean isActive() {
                    return BackpackExpansionMenu.this.bays.getItem(page.get()).getItem() instanceof ShulkerModuleItem;
                }
            });
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, 19 + c * 18, INV_Y + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 19 + c * 18, INV_Y + 58));
        }
    }

    public int page() {
        return page.get();
    }

    public int generation() {
        return gen.get();
    }

    public static void open(ServerPlayer p) {
        ItemStack chest = BackpackEquipment.worn(p);
        if (chest.isEmpty()) {
            return;
        }
        Bays b = new Bays(p, chest);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new BackpackExpansionMenu(id, inv, b), Component.translatable("backpack.mechanica.expansion.title")));
    }

    /** 0 a 9 escolhe o modulo mostrado; {@link #BACK} volta para a mochila. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < BackpackLayout.BAYS) {
            page.set(id);
            broadcastChanges();
            return true;
        }
        if (id == BACK && player instanceof ServerPlayer sp) {
            BackpackEquipment.open(sp);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        int bayEnd = BackpackLayout.BAYS;
        int viewEnd = bayEnd + BackpackLayout.MODULE_SLOTS;
        if (index < viewEnd) {
            if (!moveItemStackTo(s, viewEnd, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (s.getItem() instanceof ShulkerModuleItem) {
            if (!moveItemStackTo(s, 0, bayEnd, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!slots.get(bayEnd).isActive() || !ShulkerModuleItem.allowedInside(s) || !moveItemStackTo(s, bayEnd, viewEnd, false)) {
            return ItemStack.EMPTY;
        }
        if (s.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return bays.stillValid(player);
    }

    /** As baias, ligadas a mochila do peitoral vestido. */
    public static final class Bays extends SimpleContainer {
        private final Player player;
        private final ItemStack holder;

        public Bays(Player player, ItemStack holder) {
            super(BackpackLayout.BAYS);
            this.player = player;
            this.holder = holder;
            NonNullList<ItemStack> b = holder.get(ModDataComponents.BACKPACK.get()).bayItems();
            for (int i = 0; i < BackpackLayout.BAYS; i++) {
                super.setItem(i, b.get(i));
            }
        }

        int generation() {
            return holder.get(ModDataComponents.BACKPACK.get()).generation();
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (stillValid(player)) {
                BackpackData now = holder.get(ModDataComponents.BACKPACK.get());
                holder.set(ModDataComponents.BACKPACK.get(), now.withBays(getItems()));
            }
        }

        @Override
        public boolean stillValid(Player p) {
            return p == player && player.isAlive() && BackpackEquipment.worn(player) == holder;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof ShulkerModuleItem && generation() >= BackpackLayout.BAY_GENERATION;
        }
    }

    /** Os 27 espacos do modulo da baia escolhida: cada mudanca reescreve o modulo na baia. */
    static final class View implements Container {
        private final Bays bays;
        private final DataSlot page;
        private ItemStack cachedFrom = ItemStack.EMPTY;
        private NonNullList<ItemStack> cached = NonNullList.withSize(BackpackLayout.MODULE_SLOTS, ItemStack.EMPTY);

        View(Bays bays, DataSlot page) {
            this.bays = bays;
            this.page = page;
        }

        private ItemStack module() {
            ItemStack m = bays.getItem(Math.clamp(page.get(), 0, BackpackLayout.BAYS - 1));
            return m.getItem() instanceof ShulkerModuleItem ? m : ItemStack.EMPTY;
        }

        private NonNullList<ItemStack> items() {
            ItemStack m = module();
            if (m != cachedFrom) {
                cachedFrom = m;
                cached = m.isEmpty() ? NonNullList.withSize(BackpackLayout.MODULE_SLOTS, ItemStack.EMPTY) : ShulkerModuleItem.contents(m);
            }
            return cached;
        }

        @Override
        public int getContainerSize() {
            return BackpackLayout.MODULE_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            return items().stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int i) {
            return items().get(i);
        }

        @Override
        public ItemStack removeItem(int i, int n) {
            ItemStack s = getItem(i);
            if (s.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack out = s.split(n);
            write();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            ItemStack s = getItem(i);
            items().set(i, ItemStack.EMPTY);
            write();
            return s;
        }

        @Override
        public void setItem(int i, ItemStack s) {
            if (module().isEmpty()) {
                return; // sem modulo nao ha onde guardar
            }
            items().set(i, s);
            write();
        }

        @Override
        public void setChanged() {
            write();
        }

        /** Grava os 27 espacos no modulo e o modulo na baia (que grava na mochila). */
        private void write() {
            ItemStack m = module();
            if (m.isEmpty() || !bays.stillValid(bays.player)) {
                return;
            }
            ItemStack copy = m.copy();
            copy.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(cached));
            bays.setItem(page.get(), copy);
            cachedFrom = copy;
        }

        @Override
        public boolean stillValid(Player p) {
            return bays.stillValid(p);
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < BackpackLayout.MODULE_SLOTS; i++) {
                items().set(i, ItemStack.EMPTY);
            }
            write();
        }
    }
}
