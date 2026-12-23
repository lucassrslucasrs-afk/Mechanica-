package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Lampada de 100 W. Acende a partir de um quarto da tensao; com tensao demais, o filamento se protege e apaga. */
public final class ElectricLampBlockEntity extends WirePartBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double WATTS = 100.0;
    private static final ElectricalLoad FILAMENT = ElectricalLoad.resistive(MainsVoltage.NOMINAL * MainsVoltage.NOMINAL / WATTS);
    private static final double DARK_VOLTS = 0.25 * MainsVoltage.NOMINAL;
    /** Um pouco abaixo da nominal ja e brilho cheio. */
    private static final double BRIGHT_VOLTS = 0.9 * MainsVoltage.NOMINAL;
    private static final int MAX_LIGHT = 15;

    public ElectricLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_LAMP.get(), pos, state);
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(EnumSet.allOf(Face.class));
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setLoad(worldPosition, FILAMENT);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ElectricLampBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        LevelWires wires = LevelWires.get(server);
        double volts = wires.volts(pos);
        wires.setLoad(pos, volts > MainsVoltage.MAX ? null : FILAMENT);
        int light = volts > MainsVoltage.MAX ? 0 : (int) Math.round(MAX_LIGHT * Math.clamp((volts - DARK_VOLTS) / (BRIGHT_VOLTS - DARK_VOLTS), 0.0, 1.0));
        if (light != state.getValue(ElectricLampBlock.LEVEL)) {
            server.setBlock(pos, state.setValue(ElectricLampBlock.LEVEL, light), Block.UPDATE_ALL);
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
        return report();
    }

    @Override
    public Component report() {
        return level instanceof ServerLevel server ? Meter.text(server, worldPosition) : Component.empty();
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
