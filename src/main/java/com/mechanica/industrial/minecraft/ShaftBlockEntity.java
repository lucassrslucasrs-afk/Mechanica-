package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Eixo: transmite rotacao em linha reta. */
public final class ShaftBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final NodeSpec SPEC = NodeSpec.passive().withInertia(2.0).withFriction(new Friction(1.0, 0.02));

    public ShaftBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHAFT.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return SPEC;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return switch (getBlockState().getValue(ShaftBlock.AXIS)) {
            case X -> EnumSet.of(Face.WEST, Face.EAST);
            case Y -> EnumSet.of(Face.DOWN, Face.UP);
            case Z -> EnumSet.of(Face.NORTH, Face.SOUTH);
        };
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    /** Nada proprio: a rotacao pertence a rede. */
    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
