package com.mechanica.world.delivery;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.state.BlockState;

/** Guarda de que pedido e o caixote; o conteudo sai do pedido. */
public final class FreightCrateBlockEntity extends PersistentBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String PACKED = "packed";

    private PackedCrate packed;

    public FreightCrateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FREIGHT_CRATE.get(), pos, state);
    }

    /** Nulo num caixote vazio, do modo criativo. */
    PackedCrate packed() {
        return packed;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.CRATE.get(), packed);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        packed = input.get(ModDataComponents.CRATE.get());
        setChanged();
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        if (packed != null) {
            tag.put(PACKED, PackedCrate.CODEC.encodeStart(NbtOps.INSTANCE, packed).getOrThrow());
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        if (!tag.contains(PACKED)) {
            packed = null;
            return;
        }
        packed = PackedCrate.CODEC.parse(NbtOps.INSTANCE, tag.get(PACKED)).result().orElseThrow(() -> new DataCorruptionException("Caixote ilegivel"));
    }
}
