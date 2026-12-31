package com.mechanica.exoarmor.crafting;

import com.mechanica.exoarmor.core.ExoPiece;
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
import net.minecraft.world.item.ItemStack;

/**
 * O painel da estacao: o espaco da peca, nove de material e o inventario do jogador. Os botoes viram {@link #clickMenuButton}
 * no servidor, que confere tudo; o cliente so mostra.
 */
public final class ExoStationMenu extends AbstractContainerMenu {
    public static final int BUILD = 0;
    public static final int UPGRADE = 10;
    public static final int REPAIR = 11;
    public static final int CALIBRATE = 12;
    public static final int STOP = 13;
    public static final int INSTALL = 20;
    public static final int REMOVE = 30;
    public static final int REMOVE_UPGRADE = 50;
    /** Dados do trabalho: tipo, peca, etapa, etapas, progresso (por mil), watts, situacao, fabricacao (indice). */
    public static final int DATA = 8;

    private final ExoStationBlockEntity station;
    private final Container items;
    private final ContainerData data;

    /** No servidor. */
    public ExoStationMenu(int id, Inventory inv, ExoStationBlockEntity station) {
        super(ModMenus.EXO_STATION.get(), id);
        this.station = station;
        this.items = station.items();
        this.data = new ContainerData() {
            @Override
            public int get(int i) {
                var st = station.stages();
                return switch (i) {
                    case 0 -> station.kind().ordinal();
                    case 1 -> station.piece().ordinal();
                    case 2 -> station.work().stage();
                    case 3 -> st.size();
                    case 4 -> st.isEmpty() || station.work().stage() >= st.size() ? 0 : (int) Math.round(1000 * station.work().progress(st.get(station.work().stage()).energyJoules()));
                    case 5 -> (int) Math.round(station.watts());
                    case 6 -> station.status().ordinal();
                    case 7 -> index(station);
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

    /** No cliente: a mesma tela, com copias que o servidor preenche. */
    public ExoStationMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(ModMenus.EXO_STATION.get(), id);
        buf.readBlockPos();
        this.station = null;
        this.items = new SimpleContainer(1 + ExoStationBlockEntity.MATERIALS);
        this.data = new SimpleContainerData(DATA);
        layout(inv);
    }

    private static int index(ExoStationBlockEntity station) {
        if (station.blueprintId() == null || station.getLevel() == null) {
            return -1;
        }
        return ids(station.getLevel()).indexOf(station.blueprintId());
    }

    /** As fabricacoes em ordem, a mesma no servidor e no cliente. */
    public static java.util.List<net.minecraft.resources.ResourceLocation> ids(net.minecraft.world.level.Level level) {
        return ExoStationBlockEntity.registry(level).keySet().stream().sorted().toList();
    }

    private void layout(Inventory inv) {
        addSlot(new Slot(items, ExoStationBlockEntity.PIECE, 17, 23) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return ExoStationBlockEntity.piece(s) != null && kind() == ExoStationBlockEntity.Kind.NONE;
            }

            @Override
            public boolean mayPickup(Player p) {
                return kind() == ExoStationBlockEntity.Kind.NONE;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < ExoStationBlockEntity.MATERIALS; i++) {
            addSlot(new Slot(items, 1 + i, 8 + (i % 3) * 18, 48 + (i / 3) * 18));
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, 48 + c * 18, 164 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 48 + c * 18, 222));
        }
        addDataSlots(data);
    }

    public ExoStationBlockEntity.Kind kind() {
        return ExoStationBlockEntity.Kind.values()[Math.floorMod(data.get(0), ExoStationBlockEntity.Kind.values().length)];
    }

    public ExoPiece piece() {
        return ExoPiece.values()[Math.floorMod(data.get(1), ExoPiece.values().length)];
    }

    public int stage() {
        return data.get(2);
    }

    public int stages() {
        return data.get(3);
    }

    public double progress() {
        return data.get(4) / 1000.0;
    }

    public int watts() {
        return data.get(5);
    }

    public ExoStationBlockEntity.Status status() {
        return ExoStationBlockEntity.Status.values()[Math.floorMod(data.get(6), ExoStationBlockEntity.Status.values().length)];
    }

    public int blueprint() {
        return data.get(7);
    }

    public ItemStack pieceStack() {
        return items.getItem(ExoStationBlockEntity.PIECE);
    }

    public int count(net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 1; i <= ExoStationBlockEntity.MATERIALS; i++) {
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
        boolean ok;
        if (id >= BUILD && id < BUILD + ExoPiece.values().length) {
            ok = station.build(ExoPiece.values()[id - BUILD]);
        } else if (id == UPGRADE) {
            ok = station.upgrade();
        } else if (id == REPAIR) {
            ok = station.service(ExoService.REPAIR);
        } else if (id == CALIBRATE) {
            ok = station.service(ExoService.CALIBRATE);
        } else if (id == STOP) {
            station.stop();
            ok = true;
        } else if (id == INSTALL) {
            ok = station.installAll() > 0;
        } else if (id >= REMOVE && id < REMOVE + 10) {
            ok = station.remove(id - REMOVE);
        } else if (id >= REMOVE_UPGRADE && id < REMOVE_UPGRADE + 20) {
            ok = station.remove(id - REMOVE_UPGRADE + 50);
        } else {
            ok = false;
        }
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
        int own = 1 + ExoStationBlockEntity.MATERIALS;
        if (index < own) {
            if (!moveItemStackTo(s, own, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (slots.get(0).mayPlace(s) && !slots.get(0).hasItem()) {
            if (!moveItemStackTo(s, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(s, 1, own, false)) {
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
