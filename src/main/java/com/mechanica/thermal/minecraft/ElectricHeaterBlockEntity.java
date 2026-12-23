package com.mechanica.thermal.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.minecraft.LevelWires;
import com.mechanica.electrical.minecraft.Meter;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.thermal.grid.HeatGrid;
import java.util.EnumSet;
import java.util.Map;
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

/** Aquecedor de 30 kW com termostato. Aceita a tensao da rede e a alta, onde a mesma potencia pede menos corrente. */
public final class ElectricHeaterBlockEntity extends PersistentBlockEntity implements Operable, IMeasurable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final HeatGrid.Cell ELEMENT = new HeatGrid.Cell(12_000.0, 3_000.0, 2.0);
    private static final double RATED_WATTS = 30_000.0;
    private static final double MAX_VOLTS = 600.0;
    /** O termostato fecha aos poucos, ate esta temperatura (K). */
    private static final double MAX_KELVIN = 2000.0;
    private static final double BAND_KELVIN = 100.0;
    private static final double GLOW_KELVIN = 700.0;
    private static final double RAMP_WATTS = 400.0;
    private static final double STEP = 0.01;
    private static final String ON = "on";

    private final HeatCell heat = new HeatCell(ELEMENT, MechanicaConfig.serverSettings().ambientTemperatureKelvin());
    private boolean on = true;
    private boolean blocked;
    private double demand;
    private double asked;

    public ElectricHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_HEATER.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        heat.join(level, worldPosition);
        if (level instanceof ServerLevel server) {
            LevelWires.get(server).add(worldPosition, WirePart.terminal(EnumSet.allOf(Face.class)));
        }
    }

    private void leave() {
        heat.leave(level, worldPosition);
        if (level instanceof ServerLevel server) {
            LevelWires.get(server).remove(worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        leave();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        leave();
        super.onChunkUnloaded();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ElectricHeaterBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server, LevelWires.get(server));
        }
    }

    private void run(ServerLevel server, LevelWires wires) {
        blocked = server.hasNeighborSignal(worldPosition);
        double kelvin = heat.kelvin(level, worldPosition);
        double volts = wires.volts(worldPosition);
        double wanted = on && !blocked && volts >= MainsVoltage.MIN && volts <= MAX_VOLTS
                ? RATED_WATTS * MainsVoltage.foldback(volts) * Math.clamp((MAX_KELVIN - kelvin) / BAND_KELVIN, 0.0, 1.0) : 0.0;
        demand = Math.min(wanted, demand + RAMP_WATTS);
        if ((demand == 0.0) != (asked == 0.0) || Math.abs(demand - asked) > STEP * asked) {
            asked = demand;
            wires.setLoad(worldPosition, asked == 0.0 ? null : ElectricalLoad.constantPower(asked));
        }
        LevelHeat.get(server).setPower(worldPosition, wires.loadWatts(worldPosition));
        boolean glowing = kelvin > GLOW_KELVIN;
        if (glowing != getBlockState().getValue(ElectricHeaterBlock.LIT)) {
            server.setBlock(worldPosition, getBlockState().setValue(ElectricHeaterBlock.LIT, glowing), Block.UPDATE_ALL);
        }
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = Meter.read(level, worldPosition);
        out.put(Quantity.TEMPERATURE, heat.kelvin(level, worldPosition));
        return out;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    /** Liga e desliga. */
    @Override
    public Component useSneaking(Player player) {
        on = !on;
        setChanged();
        return report();
    }

    @Override
    public Component report() {
        Component state = Component.translatable("electric.mechanica.device." + (!on ? "off" : blocked ? "redstone" : "running"));
        Component text = state.copy().append(" | ").append(Component.translatable("heat.mechanica.celsius", Math.round(Temperature.kelvinToCelsius(heat.kelvin(level, worldPosition)))));
        return level instanceof ServerLevel server ? text.copy().append(" | ").append(Meter.text(server, worldPosition)) : text;
    }

    @Override
    public void dropContents() {}

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        heat.save(tag, level, worldPosition);
        tag.putBoolean(ON, on);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        heat.load(tag);
        on = tag.getBoolean(ON);
    }
}
