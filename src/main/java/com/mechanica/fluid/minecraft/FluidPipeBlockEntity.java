package com.mechanica.fluid.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.fluid.grid.PipePart;
import com.mechanica.industrial.minecraft.ConnectedPipeBlock;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Cano. Nao guarda nada: o fluido passa direto de uma ponta a outra. */
public final class FluidPipeBlockEntity extends PipePartBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PIPE.get(), pos, state);
    }

    @Override
    protected PipePart part() {
        EnumSet<Face> ends = EnumSet.noneOf(Face.class);
        ConnectedPipeBlock.SIDES.forEach((side, open) -> {
            if (getBlockState().getValue(open)) {
                ends.add(LevelStructureView.toFace(side));
            }
        });
        return PipePart.pipe(ends);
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
