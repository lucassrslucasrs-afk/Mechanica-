package com.mechanica.electrical.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.transformer.TransformerSpec;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Transformador. A energia passa so da entrada para a saida. */
public final class TransformerBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final TransformerSpec UP = spec(MainsVoltage.HIGH_RATIO);
    private static final TransformerSpec DOWN = spec(1.0 / MainsVoltage.HIGH_RATIO);

    public TransformerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRANSFORMER.get(), pos, state);
    }

    /** 30 kW com 2% de perda; desliga com metade a mais. */
    private static TransformerSpec spec(double ratio) {
        return new TransformerSpec(ratio, 30_000.0, 0.98, 0.004, 1.5);
    }

    private boolean raises() {
        return getBlockState().getValue(InlineBlock.ENABLED);
    }

    @Override
    protected WirePart part() {
        return WirePart.transformer(LevelStructureView.toFace(getBlockState().getValue(InlineBlock.FACING)), raises() ? UP : DOWN);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    /** Religa, se desligou por excesso. */
    @Override
    public Component useEmptyHand(Player player) {
        Component text = report();
        if (level instanceof ServerLevel server && LevelWires.get(server).tripped(worldPosition)) {
            LevelWires.get(server).resetTransformer(worldPosition);
        }
        return text;
    }

    @Override
    public Component useSneaking(Player player) {
        level.setBlock(worldPosition, getBlockState().setValue(InlineBlock.ENABLED, !raises()), Block.UPDATE_ALL);
        return report();
    }

    @Override
    public Component report() {
        Component text = Component.translatable(raises() ? "electric.mechanica.transformer.up" : "electric.mechanica.transformer.down");
        if (!(level instanceof ServerLevel server)) {
            return text;
        }
        LevelWires wires = LevelWires.get(server);
        return text.copy().append(" | ").append(wires.tripped(worldPosition) ? Component.translatable("electric.mechanica.transformer.tripped")
                : Component.translatable("electric.mechanica.transformer", Meter.number("%.0f", wires.volts(worldPosition)),
                        Meter.number("%.0f", wires.outputVolts(worldPosition)), Meter.number("%.1f", wires.transformedWatts(worldPosition) / 1000.0)));
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
