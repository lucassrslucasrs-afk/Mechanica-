package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Cabo. */
public final class ElectricCableBlockEntity extends WirePartBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public ElectricCableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_CABLE.get(), pos, state);
    }

    @Override
    protected WirePart part() {
        EnumSet<Face> ends = EnumSet.noneOf(Face.class);
        ConnectedPipeBlock.SIDES.forEach((side, open) -> {
            if (getBlockState().getValue(open)) {
                ends.add(LevelStructureView.toFace(side));
            }
        });
        return WirePart.cable(ends);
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
