package com.mechanica.structures.minecraft;

import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.world.access.AccessControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Guarda so o dono do nucleo: a cola e do mundo, e a estrutura solta e do {@link StructureManager}. */
public final class PhysicsCoreBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public PhysicsCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHYSICS_CORE.get(), pos, state);
    }

    /** O redstone age em nome de quem colocou o nucleo. */
    void activateBySignal(ServerLevel server) {
        CoreAssembly.activate(server, worldPosition, block -> AccessControl.allowed(server, owner(), block), null);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    /** Ativa. Depois disso este bloco ja nao esta no mundo. */
    @Override
    public Component useEmptyHand(Player player) {
        return level instanceof ServerLevel server ? CoreAssembly.activate(server, worldPosition, block -> AccessControl.allowed(player, block), player instanceof ServerPlayer person ? person : null) : report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return level instanceof ServerLevel server ? CoreAssembly.preview(server, worldPosition) : Component.empty();
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
