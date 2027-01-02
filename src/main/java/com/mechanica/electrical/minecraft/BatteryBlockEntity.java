package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.electrical.storage.Battery;
import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryStateNbt;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.electrical.storage.MainsBattery;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.grid.HeatPort;
import com.mechanica.thermal.grid.HeatSocket;
import com.mechanica.util.Stagger;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Bateria. Carrega e entrega so por um cabo preso nos terminais. Um condutor de calor encostado ajuda a resfria-la. */
public final class BatteryBlockEntity extends WirePartBlockEntity implements Operable, HeatSocket {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    private static final double JOULES_PER_MEGAJOULE = 1.0e6;
    /** Nome no NBT, tambem lido por {@link MountedBattery}. */
    static final String BATTERY = "battery";
    /** Intervalo entre mudancas das luzes: cada uma redesenha o pedaco do mundo em volta. */
    private static final int LIGHT_TICKS = 10;

    private MainsBattery battery = new MainsBattery(tier(), BatteryState.fresh(0.0, ambientKelvin()));
    private int shownSignal;
    /** O que a central de baterias mandou, e ate quando vale: sem ela, a bateria volta a ser livre. */
    private com.mechanica.electrical.storage.BatteryPolicy policy = com.mechanica.electrical.storage.BatteryPolicy.FREE;
    private long policyUntil;
    private boolean connected;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BATTERY.get(), pos, state);
    }

    private static double ambientKelvin() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    private BatteryTier tier() {
        return getBlockState().getBlock() instanceof BatteryBlock b ? b.tier() : BatteryTier.BASIC;
    }

    private Direction terminals() {
        return getBlockState().getValue(BatteryBlock.TERMINALS);
    }

    private boolean wired() {
        BlockState there = level == null ? null : level.getBlockState(worldPosition.relative(terminals()));
        return there != null && there.getBlock() instanceof ElectricCableBlock cable && cable.hasWireEnd(there, terminals().getOpposite());
    }

    double charge() {
        return battery.charge();
    }

    /** Leituras para a central. */
    MainsBattery battery() {
        return battery;
    }

    /** A central manda; vale por {@code ticks}. */
    void command(com.mechanica.electrical.storage.BatteryPolicy p, long now, int ticks) {
        policy = p;
        policyUntil = now + ticks;
    }

    public com.mechanica.electrical.storage.BatteryPolicy policy() {
        return policy;
    }

    /**
     * A fonte que vai para a rede, pela ordem da central. Bloqueada para entregar, so entra quando a rede esta acima da tensao
     * dela (entao so carrega); bloqueada para carregar, so entra quando a rede esta abaixo (entao so entrega).
     */
    private com.mechanica.physics.electrical.SourceModel allowed(long now, double volts, double amperes) {
        if (now > policyUntil) {
            policy = com.mechanica.electrical.storage.BatteryPolicy.FREE;
        }
        com.mechanica.physics.electrical.SourceModel s = battery.source();
        if (s == null || policy.mode() == com.mechanica.electrical.storage.BatteryPolicy.Mode.OFF) {
            return null;
        }
        double charge = battery.charge();
        if (!policy.mayDischarge(charge) && (connected ? amperes > 0.0 : volts <= s.emfVolts() + 0.2)) {
            return null;
        }
        if (!policy.mayCharge(charge) && (connected ? amperes < 0.0 : volts >= s.emfVolts() - 0.2)) {
            return null;
        }
        return s;
    }

    @Override
    protected WirePart part() {
        return WirePart.clamp(LevelStructureView.toFace(terminals()));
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
        double volts = wires.volts(worldPosition);
        double amperes = wires.amperes(worldPosition);
        battery.update(volts, connected ? amperes : 0.0, ambientKelvin(), TICK_SECONDS);
        com.mechanica.physics.electrical.SourceModel s = allowed(server.getGameTime(), volts, amperes);
        connected = s != null;
        wires.setSource(worldPosition, s);
        saveLater();
        if (Stagger.due(server.getGameTime(), LIGHT_TICKS, worldPosition.asLong())) {
            BlockState now = getBlockState().setValue(BatteryBlock.CHARGE, BatteryBlock.bars(battery.charge()))
                    .setValue(BatteryBlock.LIGHT, BatteryBlock.Light.of(battery.activity(getBlockState().getValue(BatteryBlock.LIGHT).activity())));
            if (now != getBlockState()) {
                server.setBlock(worldPosition, now, Block.UPDATE_CLIENTS);
            }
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
        String state = Battery.isWornOut(battery.spec(), battery.state()) ? "worn" : battery.stopped() ? "temperature" : !wired() ? "unplugged"
                : watts > 0.0 ? "giving" : watts < 0.0 ? "charging" : "idle";
        return Component.translatable("electric.mechanica.battery." + state, Meter.number("%.1f", Math.abs(watts) / 1000.0)).append(" | ")
                .append(Component.translatable("electric.mechanica.battery", Meter.number("%.0f", 100.0 * battery.charge()),
                        Meter.number("%.2f", battery.state().storedJoules() / JOULES_PER_MEGAJOULE),
                        Meter.number("%.0f", Temperature.kelvinToCelsius(battery.state().temperatureKelvin())), Meter.number("%.0f", 100.0 * battery.state().health())));
    }

    /** Nada cai: a carga vai dentro do item. */
    @Override
    public void dropContents() {}

    // ---------- item ----------

    /** Nulo se nunca foi usada. */
    PackedBattery packed() {
        return PackedBattery.of(battery.state());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        PackedBattery packed = packed();
        if (packed != null) {
            components.set(ModDataComponents.BATTERY.get(), packed);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        PackedBattery packed = input.get(ModDataComponents.BATTERY.get());
        if (packed != null) {
            battery = new MainsBattery(tier(), packed.unpack(tier().spec(), ambientKelvin()));
            setChanged();
        }
    }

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
