package com.mechanica.structures.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.bearing.Hinge;
import com.mechanica.structures.bearing.Mount;
import com.mechanica.structures.bearing.Swing;
import com.mechanica.structures.bearing.Travel;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Mancal: gira a estrutura em volta do bloco que encosta nele. */
public final class SwivelBearingBlockEntity extends MountBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String TRAVEL = "travel";
    private static final String KEY = "bearing.mechanica.";

    private Travel travel = Travel.FREE;
    private double turning;

    public SwivelBearingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SWIVEL_BEARING.get(), pos, state);
    }

    private Hinge hinge() {
        return new Hinge(LevelStructureView.toGridPos(worldPosition), front());
    }

    @Override
    protected Mount newMount() {
        return new Swing(hinge(), 0.0, 0);
    }

    @Override
    protected BlockPos seed() {
        return LevelStructureView.toBlockPos(hinge().origin());
    }

    @Override
    boolean fits(Mount mount) {
        return mount instanceof Swing && mount.facing() == front();
    }

    /** A frente gira junto com a estrutura. */
    @Override
    public double workRate() {
        return turning;
    }

    @Override
    protected void weigh(MountedBody held) {
        turning = held == null ? 0.0 : held.speed();
        super.weigh(held);
    }

    @Override
    protected double reach() {
        return travel.limit();
    }

    @Override
    protected void nextReach() {
        travel = travel.next();
    }

    @Override
    protected String key() {
        return KEY;
    }

    @Override
    protected Component reachName() {
        return Component.translatable(KEY + "travel." + travel.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected String speedText(double omega) {
        return String.format(Locale.ROOT, "%.1f", Rotation.radPerSecondToRpm(omega));
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(TRAVEL, travel.ordinal());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        travel = Travel.values()[Math.clamp(tag.getInt(TRAVEL), 0, Travel.values().length - 1)];
    }
}
