package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.Cog;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.registry.ModBlockEntities;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Engrenagens, junta cardan e inversor. */
public final class TransmissionBlockEntity extends ShaftNodeBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction FRICTION = new Friction(1.5, 0.03);
    private static final NodeSpec LIGHT = NodeSpec.passive().withInertia(3.0).withFriction(FRICTION);
    private static final NodeSpec HEAVY = NodeSpec.passive().withInertia(12.0).withFriction(FRICTION);

    public TransmissionBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSMISSION.get(), pos, state);
    }

    private Transmitter block() {
        return (Transmitter) getBlockState().getBlock();
    }

    @Override
    protected NodeSpec nodeSpec() {
        Cog cog = cog();
        return cog != null && cog.size() == Cog.Size.LARGE ? HEAVY : LIGHT;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return block().ends(getBlockState());
    }

    @Override
    protected Map<Face, Transmission> transmissions() {
        return block().transmissions(getBlockState());
    }

    @Override
    protected Cog cog() {
        return block().cog(getBlockState());
    }

    /** Rotacao da outra ponta. */
    @Override
    public double workRate() {
        return transmissions().values().stream().mapToDouble(t -> t.ratio() * shaftRate()).findFirst().orElse(0.0);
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
