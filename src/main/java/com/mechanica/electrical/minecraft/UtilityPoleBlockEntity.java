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
        EnumSet<Face> ends = EnumSet.allOf(Face.class);
        ends.remove(Face.UP);
        return WirePart.terminal(ends);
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
