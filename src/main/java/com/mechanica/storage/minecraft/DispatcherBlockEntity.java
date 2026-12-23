package com.mechanica.storage.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.supply.Need;
import com.mechanica.storage.supply.SupplyPlanner;
import com.mechanica.storage.transport.Belt;
import com.mechanica.storage.transport.TransportPhysics;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Expedidor. A cada viagem olha os postos que a esteira da frente alcanca, conta o que ja esta a caminho e manda um pacote
 * para quem mais precisa, com o destino marcado. Agachado muda a reserva: o minimo que fica no inventario de tras.
 */
public final class DispatcherBlockEntity extends ArmBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    /** Ticks em que o mapa das esteiras vale. */
    private static final int SCAN_TICKS = 60;
    private static final int[] RESERVES = {0, 1, 16, 64, 256, 1024};
    private static final String RESERVE = "reserve";

    private int reserve;
    private Map<GridPos, Integer> network = Map.of();
    private long scanned = Long.MIN_VALUE;
    /** Para o texto de estado. */
    private int posts;
    private int waiting;

    public DispatcherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISPATCHER.get(), pos, state);
    }

    private void scan() {
        long time = level.getGameTime();
        if (scanned == Long.MIN_VALUE || time < scanned || time - scanned >= SCAN_TICKS) {
            scanned = time;
            network = TransportGraph.reachable(level, worldPosition.relative(facing()));
        }
    }

    /** Tudo o que falta nos postos alcancados, ja descontado o que esta nas esteiras. */
    private List<Need<GridPos, Item>> needs() {
        scan();
        List<SupplyPostBlockEntity> found = new ArrayList<>();
        List<Cargo> moving = new ArrayList<>();
        for (GridPos p : network.keySet()) {
            BlockPos pos = ItemHandoff.toBlockPos(p);
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof SupplyPostBlockEntity post) {
                found.add(post);
            } else if (level.getBlockEntity(pos) instanceof TransportBlockEntity belt) {
                for (Belt.Parcel<Cargo> parcel : belt.parcels()) {
                    if (parcel.item().destination() != null) {
                        moving.add(parcel.item());
                    }
                }
            }
        }
        List<Need<GridPos, Item>> out = new ArrayList<>();
        found.forEach(post -> out.addAll(post.needs(moving, network)));
        posts = found.size();
        return SupplyPlanner.order(out);
    }

    @Override
    protected boolean transfer() {
        IItemHandler source = source();
        List<Need<GridPos, Item>> needs = needs();
        waiting = needs.size();
        if (source == null) {
            return false;
        }
        for (Need<GridPos, Item> need : needs) {
            int amount = SupplyPlanner.amount(need, SupplyPostBlockEntity.count(source, need.item()), reserve, TransportPhysics.PARCEL_ITEMS);
            if (amount > 0 && send(source, need, amount)) {
                return true;
            }
        }
        return false;
    }

    private boolean send(IItemHandler source, Need<GridPos, Item> need, int amount) {
        for (int i = 0; i < source.getSlots(); i++) {
            if (!source.getStackInSlot(i).is(need.item())) {
                continue;
            }
            ItemStack offered = source.extractItem(i, amount, true);
            if (offered.isEmpty() || !(level.getBlockEntity(ItemHandoff.toBlockPos(need.post())) instanceof SupplyPostBlockEntity post)) {
                continue;
            }
            // o que nao cabe no posto entupiria a esteira para todo mundo
            int fits = offered.getCount() - post.accept(new Cargo(offered, need.post()), true).getCount();
            fits -= fits == 0 ? 0 : give(offered.copyWithCount(fits), need.post(), true).getCount();
            if (fits > 0) {
                ItemStack rest = give(source.extractItem(i, fits, false), need.post(), false);
                if (!rest.isEmpty()) {
                    giveBack(source, rest);
                }
                return true;
            }
        }
        return false;
    }

    private ItemStack give(ItemStack stack, GridPos destination, boolean simulate) {
        return ItemHandoff.give(level, worldPosition, facing(), new Cargo(stack, destination), 0.0, false, simulate);
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        waiting = needs().size();
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        int next = 0;
        while (next < RESERVES.length - 1 && RESERVES[next] <= reserve) {
            next++;
        }
        reserve = reserve >= RESERVES[RESERVES.length - 1] ? RESERVES[0] : RESERVES[next];
        setChanged();
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable("supply.mechanica.dispatcher", rpm(), posts, waiting, reserve);
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(RESERVE, reserve);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        reserve = Validate.inRange(tag.getInt(RESERVE), 0, RESERVES[RESERVES.length - 1], RESERVE);
    }
}
