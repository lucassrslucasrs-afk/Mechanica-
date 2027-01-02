package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.CableGrade;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** O cabo dentro da torre: blindado, contato em todos os lados. */
public final class WindTowerBlockEntity extends WirePartBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public WindTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIND_TOWER.get(), pos, state);
    }

    @Override
    protected WirePart part() {
        return WirePart.cable(EnumSet.allOf(Face.class), CableGrade.ARMORED);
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
