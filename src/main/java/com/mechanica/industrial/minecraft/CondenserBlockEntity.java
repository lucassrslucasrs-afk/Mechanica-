package com.mechanica.industrial.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.Readings;
import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.fluid.grid.PipePort;
import com.mechanica.fluid.grid.PipeSocket;
import com.mechanica.industrial.steam.Condenser;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.thermal.grid.HeatPort;
import com.mechanica.thermal.grid.HeatSocket;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.VesselState;
import com.mechanica.thermal.steam.VesselStateNbt;
import com.mechanica.thermal.steam.VesselStatus;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Condensador. A turbina poe vapor; canos e baldes tiram a agua. */
public final class CondenserBlockEntity extends PersistentBlockEntity implements Operable, IMeasurable, PipeSocket, HeatSocket {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    private static final int LOOK_TICKS = 20;
    private static final double PASCAL_PER_BAR = 1.0e5;
    private static final String VESSEL = "vessel";

    private Condenser condenser = new Condenser(VesselState.EMPTY);
    private final VesselWater water = new VesselWater(() -> condenser.vessel(), false, ambientKelvin(), this::saveLater);
    private int wetSides;
    private int look;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDENSER.get(), pos, state);
    }

    private static double ambientKelvin() {
        return MechanicaConfig.serverSettings().ambientTemperatureKelvin();
    }

    SteamVessel vessel() {
        return condenser.vessel();
    }

    /** Pode receber vapor. */
    boolean ready() {
        return !hasUnreadableData() && !condenser.full() && vessel().status() != VesselStatus.RUPTURED;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, CondenserBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server);
        }
    }

    private void run(ServerLevel server) {
        if (look-- <= 0) {
            look = LOOK_TICKS - 1;
            wetSides = 0;
            for (Direction d : Direction.values()) {
                wetSides += server.getFluidState(worldPosition.relative(d)).is(FluidTags.WATER) ? 1 : 0;
            }
        }
        if (vessel().massKg() == 0.0) {
            return;
        }
        double vented = vessel().ventedKg();
        condenser.tick(wetSides, ambientKelvin(), TICK_SECONDS);
        if (vessel().ventedKg() > vented) {
            server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.03);
        }
        saveLater();
    }

    @Override
    public PipePort pipePort(Face side) {
        return side != Face.UP && !hasUnreadableData() ? water : null;
    }

    /** Condutores tambem levam embora o calor do vapor. */
    @Override
    public HeatPort heatPort(Face side) {
        return hasUnreadableData() || vessel().massKg() == 0.0 ? null : new HeatPort() {
            @Override
            public double kelvin() {
                return vessel().kelvin();
            }

            @Override
            public double heatCapacity() {
                return vessel().heatCapacity();
            }

            @Override
            public boolean wantsHeat() {
                return false;
            }

            @Override
            public void addHeat(double joules) {
                vessel().addHeat(joules);
            }
        };
    }

    IFluidHandler waterAutomation() {
        return hasUnreadableData() ? null : water;
    }

    @Override
    public Map<Quantity, Double> measurements() {
        return Readings.vessel(vessel());
    }

    // ---------- cliques ----------

    /** Balde vazio leva a agua. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        InteractionHand hand = player.getItemInHand(InteractionHand.MAIN_HAND) == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return !hasUnreadableData() && FluidUtil.interactWithFluidHandler(player, hand, water);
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
        return Component.translatable(condenser.full() ? "machine.mechanica.condenser.full" : "machine.mechanica.condenser",
                String.format(Locale.ROOT, "%.2f", vessel().pressure() / PASCAL_PER_BAR), String.format(Locale.ROOT, "%.0f", Temperature.kelvinToCelsius(vessel().kelvin())),
                water.getFluidInTank(0).getAmount(), wetSides);
    }

    /** Nao guarda itens. */
    @Override
    public void dropContents() {}

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        VesselStateNbt.save(tag, VESSEL, vessel().state());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        condenser = new Condenser(VesselStateNbt.load(tag, VESSEL));
    }
}
