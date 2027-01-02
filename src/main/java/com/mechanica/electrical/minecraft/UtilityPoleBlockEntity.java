package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** O ponto da rede no poste: junta os cabos aereos que chegam e o cabo que desce. */
public final class UtilityPoleBlockEntity extends WirePartBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public UtilityPoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.UTILITY_POLE.get(), pos, state);
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(EnumSet.allOf(Face.class)); // postes empilhados conduzem; o cabo aereo sai do isolador de cima
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
