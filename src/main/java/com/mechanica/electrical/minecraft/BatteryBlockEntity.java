package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.storage.BatteryLimit;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryStateNbt;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.electrical.storage.MainsBattery;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.thermal.grid.HeatPort;
import com.mechanica.thermal.grid.HeatSocket;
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

/** Bateria. Um condutor de calor encostado ajuda a resfria-la. */
public final class BatteryBlockEntity extends WirePartBlockEntity implements Operable, HeatSocket {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    private static final double JOULES_PER_MEGAJOULE = 1.0e6;
    private static final String BATTERY = "battery";

    private MainsBattery battery = new MainsBattery(tier(), BatteryState.fresh(0.0, ambientKelvin()));
    private int shownSignal;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BATTERY.get(), pos, state);
    }

    private static double ambientKelvin() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    private BatteryTier tier() {
        return getBlockState().getBlock() instanceof BatteryBlock b ? b.tier() : BatteryTier.BASIC;
    }

    double charge() {
        return battery.charge();
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(EnumSet.allOf(Face.class));
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setSource(worldPosition, battery.source());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BatteryBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server, LevelWires.get(server));
        }
    }

    private void run(ServerLevel server, LevelWires wires) {
        battery.update(wires.volts(worldPosition), wires.amperes(worldPosition), ambientKelvin(), TICK_SECONDS);
        wires.setSource(worldPosition, battery.source());
        saveLater();
        int bars = (int) Math.ceil(BatteryBlock.MAX_CHARGE * battery.charge() - 1.0e-3);
        if (bars != getBlockState().getValue(BatteryBlock.CHARGE)) {
            server.setBlock(worldPosition, getBlockState().setValue(BatteryBlock.CHARGE, bars), Block.UPDATE_CLIENTS);
        }
        int signal = getBlockState().getAnalogOutputSignal(server, worldPosition);
        if (signal != shownSignal) {
            shownSignal = signal;
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public HeatPort heatPort(Face side) {
        return hasUnreadableData() ? null : new HeatPort() {
            @Override
            public double kelvin() {
                return battery.state().temperatureKelvin();
            }

            @Override
            public double heatCapacity() {
                return battery.spec().thermalMassJPerK();
            }

            /** Ajuda no frio, mas nunca a esquenta alem do ambiente. */
            @Override
            public boolean wantsHeat() {
                return battery.state().temperatureKelvin() < ambientKelvin();
            }

            @Override
            public void addHeat(double joules) {
                battery.addHeat(joules);
            }
        };
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.ENERGY, battery.state().storedJoules());
        out.put(Quantity.FILL_FRACTION, battery.charge());
        out.put(Quantity.TEMPERATURE, battery.state().temperatureKelvin());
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

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        double watts = battery.watts();
        String state = battery.limit() == BatteryLimit.WORN_OUT ? "worn" : battery.limit() == BatteryLimit.TEMPERATURE ? "temperature"
                : watts > 0.0 ? "giving" : watts < 0.0 ? "charging" : "idle";
        return Component.translatable("electric.mechanica.battery." + state, Meter.number("%.1f", Math.abs(watts) / 1000.0)).append(" | ")
                .append(Component.translatable("electric.mechanica.battery", Meter.number("%.0f", 100.0 * battery.charge()),
                        Meter.number("%.2f", battery.state().storedJoules() / JOULES_PER_MEGAJOULE),
                        Meter.number("%.0f", Temperature.kelvinToCelsius(battery.state().temperatureKelvin())), Meter.number("%.0f", 100.0 * battery.state().health())));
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
        BatteryStateNbt.save(tag, BATTERY, battery.state());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        battery = new MainsBattery(tier(), BatteryStateNbt.load(tag, BATTERY, tier().spec()));
    }
}
