package com.mechanica.backpack.station;

import com.mechanica.backpack.minecraft.BackpackItem;
import com.mechanica.registry.ModMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** O painel da Estacao de Montagem: espaco da mochila, nove de material e o inventario. Os botoes sao conferidos no servidor. */
public final class BackpackStationMenu extends AbstractContainerMenu {
    public static final int BUILD = 0;
    public static final int UPGRADE = 1;
    public static final int STOP = 2;
    public static final int SERVICE = 3;
    public static final int SHULKER = 4;
    /** Tipo, etapa, etapas, progresso (por mil), watts, situacao, geracao alvo. */
    public static final int DATA = 7;

    private final BackpackStationBlockEntity station;
    private final Container items;
    private final ContainerData data;

    public BackpackStationMenu(int id, Inventory inv, BackpackStationBlockEntity station) {
        super(ModMenus.BACKPACK_STATION.get(), id);
        this.station = station;
        this.items = station.items();
        this.data = new ContainerData() {
            @Override
            public int get(int i) {
                var st = station.stages();
                int stage = station.work().stage();
                return switch (i) {
                    case 0 -> station.kind().ordinal();
                    case 1 -> stage;
                    case 2 -> st.size();
                    case 3 -> st.isEmpty() || stage >= st.size() ? 0 : (int) Math.round(1000 * station.work().progress(st.get(stage).energyJoules()));
                    case 4 -> (int) Math.round(station.watts());
                    case 5 -> station.status().ordinal();
                    case 6 -> station.current() == null ? 0 : station.current().to();
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int v) {}

            @Override
            public int getCount() {
                return DATA;
            }
        };
        layout(inv);
    }

    public BackpackStationMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(ModMenus.BACKPACK_STATION.get(), id);
        buf.readBlockPos();
        this.station = null;
        this.items = new SimpleContainer(1 + BackpackStationBlockEntity.MATERIALS);
        this.data = new SimpleContainerData(DATA);
        layout(inv);
    }

    private void layout(Inventory inv) {
        addSlot(new Slot(items, BackpackStationBlockEntity.PACK, 17, 23) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return (s.getItem() instanceof BackpackItem || s.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem
                        || s.getItem() instanceof com.mechanica.backpack.minecraft.ShulkerModuleItem) && kind() == BackpackStationBlockEntity.Kind.NONE;
            }

            @Override
            public boolean mayPickup(Player p) {
                return kind() == BackpackStationBlockEntity.Kind.NONE;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < BackpackStationBlockEntity.MATERIALS; i++) {
            addSlot(new Slot(items, 1 + i, 8 + (i % 3) * 18, 48 + (i / 3) * 18));
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, 124 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 8 + c * 18, 182));
        }
        addDataSlots(data);
    }

    public BackpackStationBlockEntity.Kind kind() {
        return BackpackStationBlockEntity.Kind.values()[Math.floorMod(data.get(0), BackpackStationBlockEntity.Kind.values().length)];
    }

    public int stage() {
        return data.get(1);
    }

    public int stages() {
        return data.get(2);
    }

    public double progress() {
        return data.get(3) / 1000.0;
    }

    public int watts() {
        return data.get(4);
    }

    public BackpackStationBlockEntity.Status status() {
        return BackpackStationBlockEntity.Status.values()[Math.floorMod(data.get(5), BackpackStationBlockEntity.Status.values().length)];
    }

    public int target() {
        return data.get(6);
    }

    public ItemStack pack() {
        return items.getItem(BackpackStationBlockEntity.PACK);
    }

    public int count(Item item) {
        int n = 0;
        for (int i = 1; i <= BackpackStationBlockEntity.MATERIALS; i++) {
            if (items.getItem(i).is(item)) {
                n += items.getItem(i).getCount();
            }
        }
        return n;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (station == null || !com.mechanica.world.access.AccessControl.check(player, station)) {
            return false;
        }
        boolean ok = switch (id) {
            case BUILD -> station.build();
            case UPGRADE -> station.upgrade();
            case SERVICE -> station.service();
            case SHULKER -> station.shulker();
            case STOP -> {
                station.stop();
                yield true;
            }
            default -> false;
        };
        broadcastChanges();
        return ok;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        int own = 1 + BackpackStationBlockEntity.MATERIALS;
        if (index < own) {
            if (!moveItemStackTo(s, own, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (slots.get(0).mayPlace(s) && !slots.get(0).hasItem()) {
            if (!moveItemStackTo(s, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (s.getItem() instanceof BackpackItem || s.getItem() instanceof com.mechanica.backpack.minecraft.BackpackPropulsionItem || !moveItemStackTo(s, 1, own, false)) {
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
        return station == null || (!station.isRemoved() && player.distanceToSqr(station.getBlockPos().getCenter()) < 64.0);
    }
}
