package com.mechanica.backpack.minecraft;

import com.mechanica.backpack.BackpackGeneration;
import com.mechanica.backpack.BackpackLayout;
import com.mechanica.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A tela da mochila: cinco compartimentos a esquerda, os 45 espacos no meio, as cinco melhorias a direita e o inventario do
 * jogador embaixo. O servidor confere cada espaco pela regra dele; o cliente so mostra.
 */
public final class BackpackMenu extends AbstractContainerMenu {
    public static final int WIDTH = 320;
    /** Onde comeca o painel eletrico, a direita das melhorias. */
    public static final int PANEL_X = 220;
    public static final int HEIGHT = 207;
    public static final int MAIN_X = 29;
    public static final int MAIN_Y = 18;
    public static final int SIDE_X = 7;
    public static final int UPGRADE_X = 195;
    public static final int INV_Y = 125;

    private final Container items;
    /** A geracao vai ao cliente como dado da tela, para ele saber quantas melhorias estao liberadas. */
    private final DataSlot level;

    /** No servidor. */
    public BackpackMenu(int id, Inventory inv, BackpackInventory items) {
        this(id, inv, items, DataSlot.standalone());
        level.set(items.data().generation());
    }

    /** No cliente (o pacote extra e opcional: a geracao chega logo depois como dado). */
    public BackpackMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(BackpackLayout.SIZE), DataSlot.standalone());
        level.set(buf == null ? 1 : buf.readVarInt());
    }

    private BackpackMenu(int id, Inventory inv, Container items, DataSlot level) {
        super(ModMenus.BACKPACK.get(), id);
        this.items = items;
        this.level = level;
        addDataSlot(level);
        for (int i = 0; i < BackpackLayout.SIZE; i++) {
            int x;
            int y;
            switch (BackpackLayout.kind(i)) {
                case MAIN -> {
                    x = MAIN_X + (i % 9) * 18;
                    y = MAIN_Y + (i / 9) * 18;
                }
                case SIDE -> {
                    x = SIDE_X;
                    y = MAIN_Y + (i - BackpackLayout.FIRST_SIDE) * 18;
                }
                default -> {
                    x = UPGRADE_X;
                    y = MAIN_Y + (i - BackpackLayout.FIRST_UPGRADE) * 18;
                }
            }
            addSlot(new PackSlot(items, i, x, y));
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, MAIN_X + c * 18, INV_Y + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, MAIN_X + c * 18, INV_Y + 58));
        }
    }

    public Container container() {
        return items;
    }

    public BackpackGeneration generation() {
        return BackpackGeneration.of(level.get());
    }

    private final class PackSlot extends Slot {
        PackSlot(Container c, int index, int x, int y) {
            super(c, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack s) {
            return BackpackRules.accepts(getContainerSlot(), s, generation()) && !BackpackRules.duplicate(container, getContainerSlot(), s);
        }

        @Override
        public int getMaxStackSize() {
            BackpackLayout.Kind k = BackpackLayout.kind(getContainerSlot());
            return k == BackpackLayout.Kind.UPGRADE || getContainerSlot() == BackpackLayout.Compartment.ENERGY.slot() ? 1 : super.getMaxStackSize();
        }

        @Override
        public boolean isActive() {
            return BackpackLayout.unlocked(getContainerSlot(), generation());
        }
    }

    public static final int LANTERN_MODE = 0;
    public static final int LANTERN_LEVEL = 1;
    public static final int MAGNET = 2;
    public static final int RADIUS_DOWN = 3;
    public static final int RADIUS_UP = 4;
    public static final int PRIORITY = 5;
    public static final int THRUST_TOGGLE = 6;
    public static final int THRUST_INTENSITY = 7;
    public static final int THRUST_PRIMARY = 8;

    /** Botoes do painel eletrico: conferidos e gravados no servidor, na mochila montada. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(items instanceof BackpackInventory inv) || !inv.stillValid(player) || generation().level() < 2) {
            return false;
        }
        ItemStack holder = inv.holder();
        if (id >= THRUST_TOGGLE && id <= THRUST_PRIMARY) { // escolhas do modulo de propulsao ficam no modulo
            for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
                ItemStack m = inv.getItem(i);
                if (m.getItem() instanceof BackpackPropulsionItem) {
                    BackpackModuleData md = BackpackPropulsionItem.data(m);
                    ItemStack copy = m.copy();
                    copy.set(com.mechanica.registry.ModDataComponents.BACKPACK_MODULE.get(),
                            id == THRUST_TOGGLE ? md.toggle() : id == THRUST_INTENSITY ? md.nextIntensity() : md.swapPrimary());
                    inv.setItem(i, copy);
                    return true;
                }
            }
            return false;
        }
        BackpackData d = holder.get(com.mechanica.registry.ModDataComponents.BACKPACK.get());
        var s = d.settings();
        var next = switch (id) {
            case LANTERN_MODE -> s.nextLantern();
            case LANTERN_LEVEL -> s.nextLevel();
            case MAGNET -> s.toggleMagnet();
            case RADIUS_DOWN -> s.radius(player.isShiftKeyDown() ? -5 : -1);
            case RADIUS_UP -> s.radius(player.isShiftKeyDown() ? 5 : 1);
            case PRIORITY -> s.swapPriority();
            default -> null;
        };
        if (next == null) {
            return false;
        }
        holder.set(com.mechanica.registry.ModDataComponents.BACKPACK.get(), d.withSettings(next));
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            BackpackPower.touch(sp);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        int own = BackpackLayout.SIZE;
        if (index < own) {
            if (!moveItemStackTo(s, own, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // primeiro o compartimento que combina, depois melhoria, depois o resto
            boolean moved = false;
            for (int i = BackpackLayout.FIRST_SIDE; i < own && !s.isEmpty(); i++) {
                if (slots.get(i).mayPlace(s) && slots.get(i).isActive() && moveItemStackTo(s, i, i + 1, false)) {
                    moved = true;
                }
            }
            if (!s.isEmpty() && BackpackRules.accepts(0, s, generation()) && moveItemStackTo(s, 0, BackpackLayout.MAIN, false)) {
                moved = true;
            }
            if (!moved) {
                return ItemStack.EMPTY;
            }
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
        return items.stillValid(player);
    }
}
