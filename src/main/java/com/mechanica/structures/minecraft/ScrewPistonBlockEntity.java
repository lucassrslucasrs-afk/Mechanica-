package com.mechanica.structures.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.bearing.Mount;
import com.mechanica.structures.bearing.Slide;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Pistao de rosca: empurra a estrutura em linha reta. Ela pode virar blocos com a haste esticada, e ser presa de novo ali. */
public final class ScrewPistonBlockEntity extends MountBlockEntity {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int DEFAULT_STROKE = 4;
    private static final String STROKE = "stroke";
    private static final String SIDE = "side";
    private static final String KEY = "piston.mechanica.";

    private int stroke = DEFAULT_STROKE;
    /** Sentido do eixo que estica, enquanto a haste esta esticada; 0 = o primeiro em que ele girar. */
    private int side;

    public ScrewPistonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCREW_PISTON.get(), pos, state);
    }

    /** Quanto a haste ficou esticada sem segurar nada (blocos). */
    private int parked() {
        return getBlockState().getValue(ScrewPistonBlock.EXTENSION);
    }

    private void park(int blocks, int toward) {
        side = blocks == 0 ? 0 : toward;
        level.setBlock(worldPosition, getBlockState().setValue(ScrewPistonBlock.EXTENSION, blocks), Block.UPDATE_CLIENTS);
        setChanged();
    }

    @Override
    protected Mount newMount() {
        int start = side == 0 ? 0 : parked();
        return new Slide(LevelStructureView.toGridPos(worldPosition), front(), side * start, side);
    }

    @Override
    protected BlockPos seed() {
        return worldPosition.relative(getBlockState().getValue(MountBlock.FACING), 1 + (side == 0 ? 0 : parked()));
    }

    @Override
    boolean fits(Mount mount) {
        return mount instanceof Slide && mount.facing() == front();
    }

    @Override
    protected void settled(Mount mount) {
        park((int) Math.min(ScrewPistonBlock.MAX_EXTENSION, Math.abs(Math.rint(mount.value()))), mount.side());
    }

    /** Sem nada na ponta, a haste volta para dentro. */
    @Override
    protected Component nothing() {
        if (parked() == 0) {
            return super.nothing();
        }
        park(0, 0);
        return Component.translatable(KEY + "retracted");
    }

    @Override
    protected double reach() {
        return stroke;
    }

    @Override
    protected void nextReach() {
        stroke = stroke % ScrewPistonBlock.MAX_EXTENSION + 1;
    }

    @Override
    protected String key() {
        return KEY;
    }

    @Override
    protected Component reachName() {
        return Component.translatable(KEY + "stroke", stroke);
    }

    @Override
    protected String speedText(double speed) {
        return String.format(Locale.ROOT, "%.2f", speed);
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(STROKE, stroke);
        tag.putInt(SIDE, side);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        stroke = Math.clamp(tag.getInt(STROKE), 1, ScrewPistonBlock.MAX_EXTENSION);
        side = Integer.signum(tag.getInt(SIDE));
    }
}
