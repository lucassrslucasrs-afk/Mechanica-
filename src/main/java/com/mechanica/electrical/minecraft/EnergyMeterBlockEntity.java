package com.mechanica.electrical.minecraft;

import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Medidor: um contato sempre fechado, que le o que passa e soma a energia. Agachado zera a soma. */
public final class EnergyMeterBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    private static final double WATTS_PER_LEVEL = 1000.0;

    private double joules;
    private double watts;
    private int signal;

    public EnergyMeterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_METER.get(), pos, state);
    }

    @Override
    protected WirePart part() {
        return WirePart.gate(com.mechanica.structures.minecraft.LevelStructureView.toFace(getBlockState().getValue(InlineBlock.FACING)), null);
    }

    int signal() {
        return signal;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EnergyMeterBlockEntity be) {
        if (level instanceof ServerLevel server) {
            LevelWires wires = LevelWires.get(server);
            be.watts = Math.abs(wires.volts(pos) * wires.amperes(pos));
            be.joules += be.watts * TICK_SECONDS;
            be.saveLater();
            int now = (int) Math.min(15, Math.ceil(be.watts / WATTS_PER_LEVEL - 1.0e-9));
            if (now != be.signal) {
                be.signal = now;
                server.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        joules = 0.0;
        return report();
    }

    @Override
    public Component report() {
        if (!(level instanceof ServerLevel server)) {
            return Component.empty();
        }
        return Meter.text(server, worldPosition).copy().append(" | ").append(Component.translatable("renewable.mechanica.meter",
                String.format(Locale.ROOT, "%.2f", joules / 3.6e6)));
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble("joules", joules);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        joules = tag.getDouble("joules");
    }
}
