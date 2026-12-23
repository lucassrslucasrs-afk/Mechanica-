package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.steam.SteamEngine;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.TurbineStep;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Turbina: gasta o vapor da caldeira com mais pressao e o entrega ao condensador ou ao ar. */
public final class SteamTurbineBlockEntity extends ShaftNodeBlockEntity implements IControllable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;
    private static final double INERTIA = 30.0;
    private static final Friction BEARINGS = new Friction(5.0, 0.1);
    /** Ticks entre buscas pelas linhas de vapor. */
    private static final int SEARCH_TICKS = 20;
    /** Mudanca de potencia que vale refazer a conta da rede. */
    private static final double POWER_STEP = 0.02;
    private static final int PUFF_TICKS = 8;
    private static final double PASCAL_PER_BAR = 1.0e5;
    private static final String ON = "on";
    private static final String TRIPPED = "tripped";

    private SteamEngine engine = new SteamEngine(false);
    private boolean on = true;
    private boolean blocked;
    private int search;
    private List<BlockPos> boilers = List.of();
    private List<BlockPos> condensers = List.of();
    private double inputWatts;
    private double inletPressure;
    private boolean condensing;
    private TurbineStep.Status status = TurbineStep.Status.CLOSED;

    public SteamTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STEAM_TURBINE.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(SteamEngine.TURBINE.torque(), inputWatts, 1).withInertia(INERTIA).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(LevelStructureView.toFace(getBlockState().getValue(SteamTurbineBlock.FACING).getOpposite()));
    }

    /** O rotor a vista gira com o eixo. */
    @Override
    public double workRate() {
        return Math.abs(shaftRate());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SteamTurbineBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData() && LevelShafts.get(server).contains(pos)) {
            be.run(server);
        }
    }

    private void run(ServerLevel server) {
        if (search-- <= 0) {
            search = SEARCH_TICKS - 1;
            boilers = SteamPipeBlock.machines(server, worldPosition, Direction.UP, BoilerBlock.class::isInstance);
            condensers = SteamPipeBlock.machines(server, worldPosition, Direction.DOWN, CondenserBlock.class::isInstance);
        }
        blocked = server.hasNeighborSignal(worldPosition);
        BoilerBlockEntity boiler = strongest(server);
        inletPressure = boiler == null ? 0.0 : boiler.vessel().pressure();
        CondenserBlockEntity condenser = null;
        for (BlockPos p : condensers) {
            if (condenser == null && server.isLoaded(p) && server.getBlockEntity(p) instanceof CondenserBlockEntity c && c.ready()) {
                condenser = c;
            }
        }
        condensing = condenser != null;
        double watts = 0.0;
        status = TurbineStep.Status.CLOSED;
        if (boiler != null && on && !blocked) {
            SteamVessel exhaust = condenser == null ? null : condenser.vessel();
            TurbineStep step = engine.tick(boiler.vessel(), exhaust, shaftState().omega(), TICK_SECONDS);
            status = step.status();
            watts = step.inputWatts();
            if (!condensing && step.exhaust().massKg() > 0.0 && server.getGameTime() % PUFF_TICKS == 0) {
                server.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() - 0.1, worldPosition.getZ() + 0.5, 2, 0.2, 0.05, 0.2, 0.03);
            }
        }
        if ((watts == 0.0) != (inputWatts == 0.0) || Math.abs(watts - inputWatts) > POWER_STEP * inputWatts) {
            inputWatts = watts;
            LevelShafts.get(server).setInputPower(worldPosition, watts);
        }
    }

    /** A caldeira com mais pressao: varias na mesma linha acabam se igualando. */
    private BoilerBlockEntity strongest(ServerLevel server) {
        BoilerBlockEntity best = null;
        for (BlockPos p : boilers) {
            if (server.isLoaded(p) && server.getBlockEntity(p) instanceof BoilerBlockEntity b
                    && (best == null || b.vessel().pressure() > best.vessel().pressure())) {
                best = b;
            }
        }
        return best;
    }

    Component describe() {
        String reason = !on ? "off" : blocked ? "redstone" : boilers.isEmpty() ? "no_boiler" : status == TurbineStep.Status.OVERSPEED_TRIP ? "overspeed"
                : inputWatts == 0.0 ? "waiting" : condensing ? "condensing" : "venting";
        return Component.translatable("machine.mechanica.turbine." + reason, String.format(Locale.ROOT, "%.1f", inletPressure / PASCAL_PER_BAR),
                String.format(Locale.ROOT, "%.1f", Math.abs(shaftState().powerWatts()) / 1000.0));
    }

    // ---------- IControllable ----------

    @Override
    public boolean isOn() {
        return on;
    }

    @Override
    public void switchOn(boolean value) {
        on = value;
        setChanged();
    }

    /** O regulador cuida disso. */
    @Override
    public boolean canThrottle() {
        return false;
    }

    @Override
    public double throttle() {
        return on ? 1.0 : 0.0;
    }

    @Override
    public void setThrottle(double fraction) {
        throw new UnsupportedOperationException("A turbina nao tem acelerador");
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(ON, on);
        tag.putBoolean(TRIPPED, engine.tripped());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        on = tag.getBoolean(ON);
        engine = new SteamEngine(tag.getBoolean(TRIPPED));
    }
}
