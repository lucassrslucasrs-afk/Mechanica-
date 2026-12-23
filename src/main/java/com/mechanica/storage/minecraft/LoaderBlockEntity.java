package com.mechanica.storage.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.transport.TransportPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Carregador: leva o primeiro item que o destino aceita. */
public final class LoaderBlockEntity extends ArmBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public LoaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOADER.get(), pos, state);
    }

    @Override
    protected boolean transfer() {
        IItemHandler source = source();
        if (source == null) {
            return false;
        }
        for (int i = 0; i < source.getSlots(); i++) {
            ItemStack offered = source.extractItem(i, TransportPhysics.PARCEL_ITEMS, true);
            if (offered.isEmpty()) {
                continue;
            }
            int fits = offered.getCount() - give(offered, true).getCount();
            if (fits > 0) {
                ItemStack rest = give(source.extractItem(i, fits, false), false);
                if (!rest.isEmpty()) {
                    giveBack(source, rest);
                }
                return true;
            }
        }
        return false;
    }

    private ItemStack give(ItemStack stack, boolean simulate) {
        return ItemHandoff.give(level, worldPosition, facing(), new Cargo(stack, null), 0.0, true, simulate);
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable(isWorking() ? "transport.mechanica.loader.working" : "transport.mechanica.loader.waiting",
                rpm());
    }

    // ---------- persistencia: nada proprio ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
