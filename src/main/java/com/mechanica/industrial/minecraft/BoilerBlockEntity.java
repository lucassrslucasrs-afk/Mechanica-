package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.api.machine.MachineState;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.Readings;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.fluid.grid.PipePort;
import com.mechanica.fluid.grid.PipeSocket;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.steam.Boiler;
import com.mechanica.physics.units.Temperature;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.combustion.CombustionStep;
import com.mechanica.thermal.combustion.FireboxState;
import com.mechanica.thermal.combustion.FireboxStateNbt;
import com.mechanica.thermal.combustion.FireboxStatus;
import com.mechanica.thermal.grid.HeatPort;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.VesselState;
import com.mechanica.thermal.steam.VesselStateNbt;
import com.mechanica.thermal.steam.VesselStatus;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/** Caldeira: queima o combustivel e guarda agua e vapor sob pressao. Quem tira o vapor sao as turbinas. */
public final class BoilerBlockEntity extends HotMachineBlockEntity implements PipeSocket {
    private static final String VESSEL = "vessel";
    private static final String BURNING = "burning";
    private static final double PASCAL_PER_BAR = 1.0e5;

    private final IItemHandler input = new InsertOnlyHandler(items);
    private Boiler boiler = new Boiler(VesselState.EMPTY, FireboxState.EMPTY);
    private final VesselWater water = new VesselWater(() -> boiler.vessel(), true, ambientKelvin(), this::saveLater);

    public BoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOILER.get(), pos, state, 1, Boiler.FUEL_WATTS);
    }

    SteamVessel vessel() {
        return boiler.vessel();
    }

    IItemHandler automation() {
        return input;
    }

    private boolean hasWaterSide(Face side) {
        return side != Face.UP && side != LevelStructureView.toFace(getBlockState().getValue(MachineBlock.FACING));
    }

    @Override
    public PipePort pipePort(Face side) {
        return hasWaterSide(side) && !hasUnreadableData() ? water : null;
    }

    /** Para canos de outros mods. */
    IFluidHandler waterAutomation() {
        return hasUnreadableData() ? null : water;
    }

    /** Calor de fora obedece as mesmas protecoes do fogo. */
    @Override
    protected HeatPort heatBody() {
        SteamVessel v = vessel();
        return v.massKg() == 0.0 ? null : new HeatPort() {
            @Override
            public double kelvin() {
                return v.kelvin();
            }

            @Override
            public double heatCapacity() {
                return v.heatCapacity();
            }

            @Override
            public boolean wantsHeat() {
                return !boiler.lowWater() && v.pressure() < Boiler.WORKING_PRESSURE;
            }

            @Override
            public void addHeat(double joules) {
                v.addHeat(joules);
            }
        };
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return isFuel(stack);
    }

    /** Balde de agua com a caldeira fria; o resto, como nas outras maquinas. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        InteractionHand hand = player.getItemInHand(InteractionHand.MAIN_HAND) == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        return !hasUnreadableData() && FluidUtil.interactWithFluidHandler(player, hand, water) || super.useItem(stack, player);
    }

    @Override
    protected void run(ServerLevel server) {
        Optional<MachineIssue> stop = stopped();
        double vented = vessel().ventedKg();
        CombustionStep step = boiler.tick(stop.isEmpty(), supply(), ambientKelvin(), TICK_SECONDS);
        burned(step.fuelJoules());
        if (vessel().massKg() > 0.0) {
            saveLater();
        }
        if (vessel().ventedKg() > vented) {
            server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.05);
        }
        MachineIssue issue = stop.orElse(vessel().status() == VesselStatus.RUPTURED ? MachineIssue.of(MachineIssue.Kind.WORN_OUT)
                : boiler.lowWater() ? MachineIssue.of(MachineIssue.Kind.NO_WATER)
                : step.status() == FireboxStatus.NO_FUEL && !heatedFromOutside() ? MachineIssue.of(MachineIssue.Kind.NO_FUEL) : null);
        setState(issue == null ? MachineState.OPERATING : issue.state(), issue);
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.putAll(Readings.vessel(vessel()));
        return out;
    }

    @Override
    protected Component summary() {
        return Component.translatable("machine.mechanica.report.hot", number("%.0f", Temperature.kelvinToCelsius(vessel().kelvin())),
                number("%.0f", 100.0 * machine().wear().effectiveWear()));
    }

    @Override
    protected Component details() {
        return Component.translatable("machine.mechanica.boiler", number("%.1f", vessel().pressure() / PASCAL_PER_BAR), water.getFluidInTank(0).getAmount(),
                items.getStackInSlot(FUEL_SLOT).getCount());
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.ENGINE.get();
    }

    // ---------- persistencia ----------

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeData(tag, registries);
        VesselStateNbt.save(tag, VESSEL, vessel().state());
        FireboxStateNbt.save(tag, BURNING, boiler.fire());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        VesselState vessel = VesselStateNbt.load(tag, VESSEL);
        FireboxState fire = FireboxStateNbt.load(tag, BURNING);
        super.readData(tag, registries);
        boiler = new Boiler(vessel, fire);
    }
}
