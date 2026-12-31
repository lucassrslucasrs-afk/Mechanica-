package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.network.Face;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.turbine.TurbineKind;
import com.mechanica.industrial.turbine.TurbineLayout;
import com.mechanica.industrial.turbine.TurbinePart;
import com.mechanica.industrial.turbine.TurbinePerformance;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.steam.SteamTurbine;
import com.mechanica.thermal.steam.SteamVessel;
import com.mechanica.thermal.steam.TurbineSpec;
import com.mechanica.thermal.steam.TurbineStep;
import com.mechanica.world.effect.Effects;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Turbina ou maquina a vapor montada. A cada segundo refaz o reconhecimento e procura o que a alimenta: caldeiras pelos
 * canos da camara de vapor, condensadores pelos canos das carcacas e distribuidores, a coluna de agua em cima da tomada
 * d'agua. A turbina a gas queima os galoes guardados no controlador.
 */
public final class BuiltTurbineBlockEntity extends ShaftNodeBlockEntity implements IControllable, IndustrialController {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(5.0, 0.1);
    private static final int INTERVAL = 20;
    private static final double TICK = 0.05;
    private static final double STEP = 0.02;
    private static final double RESET_FRACTION = 0.9;
    private static final int PUFF_TICKS = 5;

    private TurbineLayout layout = TurbineLayout.empty();
    private boolean on = true;
    private boolean blocked;
    private boolean tripped;
    private int wait;
    private List<BlockPos> boilers = List.of();
    private List<BlockPos> condensers = List.of();
    private int head;
    private double inputWatts;
    private double fuelJoules;
    private double pressure;
    private boolean condensing;
    private final com.mechanica.industrial.panel.PartWear wear = new com.mechanica.industrial.panel.PartWear();
    private boolean protect = true;
    private double limit = 1.0;
    private double consumed;
    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof FuelCanisterItem;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public BuiltTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUILT_TURBINE.get(), pos, state);
    }

    public ItemStackHandler fuel() {
        return fuel;
    }

    public TurbineLayout layout() {
        return layout;
    }

    public int head() {
        return head;
    }

    private TorqueSource torque() {
        return layout.kind().steam() ? TurbinePerformance.steamSpec(layout, 1).torque() : TurbinePerformance.torque(layout, head);
    }

    @Override
    protected NodeSpec nodeSpec() {
        boolean works = layout.valid();
        return (works ? NodeSpec.source(torque(), inputWatts, 1) : NodeSpec.passive()).withInertia(works ? TurbinePerformance.inertia(layout) : 10.0)
                .withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return layout.valid() && layout.coupling() != null ? Set.of(layout.coupling().opposite())
                : Set.of(LevelStructureView.toFace(getBlockState().getValue(BuiltTurbineBlock.FACING).getOpposite()));
    }

    /** O rotor a vista gira com o eixo. */
    @Override
    public double workRate() {
        return Math.abs(shaftRate());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BuiltTurbineBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server);
        }
    }

    private void run(ServerLevel server) {
        if (wait-- <= 0) {
            wait = INTERVAL - 1;
            int before = head;
            if (refresh(server) || (layout.valid() && layout.kind() == TurbineKind.HYDRAULIC && head != before)) {
                inputWatts = 0.0;
                rejoin();
            }
            blocked = server.hasNeighborSignal(worldPosition);
        }
        double omega = shaftState().omega();
        tripped = TurbinePerformance.overspeed(omega) || (tripped && Math.abs(omega) > RESET_FRACTION * TurbinePerformance.ratedOmega() * TurbinePerformance.TRIP_RPM
                / TurbinePerformance.RATED_RPM);
        double watts = 0.0;
        pressure = 0.0;
        if (layout.valid() && on && !blocked && !tripped && !stopped()) {
            double open = Math.min(limit, TurbinePerformance.governor(omega));
            watts = switch (layout.kind()) {
                case STEAM_TURBINE, STEAM_ENGINE -> steam(server, omega, open);
                case HYDRAULIC -> TurbinePerformance.waterWatts(layout, head) * open;
                case GAS -> burn(TurbinePerformance.inputWatts(layout, 0) * open);
            };
        }
        consumed = watts;
        if (layout.valid()) {
            double rated = Math.max(1.0, TurbinePerformance.inputWatts(layout, head));
            double heat = layout.kind() == TurbineKind.GAS ? 0.6 + 0.4 * (1.0 - TurbinePerformance.coolingLimit(layout)) : 0.5;
            wear.work(watts > 0.0, watts / rated, heat, TICK);
            watts *= wear.factor();
        }
        if ((watts == 0.0) != (inputWatts == 0.0) || Math.abs(watts - inputWatts) > STEP * inputWatts) {
            inputWatts = watts;
            setShaftPower(watts);
        }
    }

    /** Cada caldeira com vapor alimenta a sua parte dos bocais. */
    private double steam(ServerLevel server, double omega, double open) {
        List<BoilerBlockEntity> live = new ArrayList<>();
        for (BlockPos p : boilers) {
            if (server.isLoaded(p) && server.getBlockEntity(p) instanceof BoilerBlockEntity b) {
                live.add(b);
                pressure = Math.max(pressure, b.vessel().pressure());
            }
        }
        if (live.isEmpty()) {
            return 0.0;
        }
        SteamVessel exhaust = null;
        for (BlockPos p : condensers) {
            if (exhaust == null && server.isLoaded(p) && server.getBlockEntity(p) instanceof CondenserBlockEntity c && c.ready()) {
                exhaust = c.vessel();
            }
        }
        condensing = exhaust != null;
        TurbineSpec spec = TurbinePerformance.steamSpec(layout, live.size());
        double watts = 0.0;
        boolean vented = false;
        for (BoilerBlockEntity b : live) {
            TurbineStep step = new SteamTurbine(spec, false).run(b.vessel(), exhaust, omega, open, TICK);
            watts += step.inputWatts();
            vented |= step.exhaust().massKg() > 0.0;
        }
        if (vented && !condensing && server.getGameTime() % PUFF_TICKS == 0) {
            Effects.steam(server, Vec3.atCenterOf(worldPosition).add(0.0, 0.6, 0.0), 2);
        }
        return watts;
    }

    /** Queima o combustivel guardado: tira um galao quando acaba o que ja esta queimando. */
    private double burn(double wanted) {
        double need = wanted * TICK;
        if (fuelJoules < need) {
            ItemStack stack = fuel.getStackInSlot(0);
            if (stack.getItem() instanceof FuelCanisterItem canister) {
                fuel.extractItem(0, 1, false);
                fuelJoules += canister.kind().heatingValueJPerKg() * FuelCanisterItem.KG;
            }
        }
        double used = Math.min(need, fuelJoules);
        fuelJoules -= used;
        return used / TICK;
    }

    /** @return verdadeiro se a maquina mudou */
    private boolean refresh(ServerLevel level) {
        Optional<TurbineLayout> now = TurbineLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!level.isLoaded(at)) {
                return null;
            }
            Block block = level.getBlockState(at).getBlock();
            return block instanceof TurbinePartBlock part ? Optional.of(Optional.of(part.part()))
                    : block instanceof BuiltTurbineBlock ? Optional.of(Optional.empty()) : Optional.empty();
        });
        if (now.isEmpty()) {
            return false;
        }
        boolean changed = !now.get().equals(layout);
        layout = now.get();
        java.util.Set<GridPos> working = new java.util.HashSet<>(layout.where(TurbinePart.BLADES));
        working.addAll(layout.where(TurbinePart.PISTON));
        wear.track(working);
        if (layout.valid()) {
            boilers = find(level, TurbinePart.STEAM_INLET, BoilerBlock.class);
            condensers = find(level, layout.kind() == TurbineKind.STEAM_ENGINE ? TurbinePart.DISTRIBUTOR : TurbinePart.CASING, CondenserBlock.class);
            condensers = condensers.isEmpty() ? find(level, TurbinePart.EXPANSION_CHAMBER, CondenserBlock.class) : condensers;
            head = layout.kind() == TurbineKind.HYDRAULIC ? measureHead(level) : 0;
        }
        return changed;
    }

    private List<BlockPos> find(ServerLevel level, TurbinePart from, Class<? extends Block> wanted) {
        Set<BlockPos> out = new LinkedHashSet<>();
        for (GridPos g : layout.where(from)) {
            BlockPos p = LevelStructureView.toBlockPos(g);
            for (Direction d : Direction.values()) {
                out.addAll(SteamPipeBlock.machines(level, p, d, wanted::isInstance));
            }
        }
        return List.copyOf(out);
    }

    /** A maior coluna de agua em cima de uma tomada d'agua, em blocos. */
    private int measureHead(ServerLevel level) {
        int best = 0;
        for (GridPos g : layout.where(TurbinePart.WATER_INTAKE)) {
            BlockPos p = LevelStructureView.toBlockPos(g);
            int h = 0;
            while (h < TurbinePerformance.MAX_HEAD && level.isLoaded(p.above(h + 1)) && level.getFluidState(p.above(h + 1)).is(FluidTags.WATER)) {
                h++;
            }
            best = Math.max(best, h);
        }
        return best;
    }

    /** "Turbina a vapor, M1, 4 estagios, 60 kW, rotor a 3000 RPM, 24 bar" ou o que falta. */
    public Component describe() {
        MutableComponent text = Component.empty();
        if (!layout.valid()) {
            String separator = "";
            for (TurbineLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
                separator = ", ";
            }
            return text;
        }
        text.append(Component.translatable("turbine.mechanica.recognized", Component.translatable(layout.kind().translationKey()), TurbinePerformance.capacity(layout, head).name(),
                layout.stages(), Math.round(TurbinePerformance.shaftWatts(layout, head) / 1000.0), Math.round(TurbinePerformance.rotorRpm(layout, shaftState().omega())),
                Math.round(100.0 * TurbinePerformance.efficiency(layout)), String.format(Locale.ROOT, "%.1f", Math.abs(shaftState().powerWatts()) / 1000.0)));
        text.append(", ").append(switch (layout.kind()) {
            case STEAM_TURBINE, STEAM_ENGINE -> boilers.isEmpty() ? Component.translatable("turbine.mechanica.no_boiler")
                    : Component.translatable(condensing ? "turbine.mechanica.steam_condensing" : "turbine.mechanica.steam_venting", boilers.size(),
                            String.format(Locale.ROOT, "%.1f", pressure / 1.0e5));
            case HYDRAULIC -> Component.translatable("turbine.mechanica.head", head);
            case GAS -> fuel.getStackInSlot(0).isEmpty() && fuelJoules <= 0.0 ? Component.translatable("turbine.mechanica.no_fuel")
                    : Component.translatable("turbine.mechanica.fuel", fuel.getStackInSlot(0).getCount());
        });
        int cooling = TurbinePerformance.coolingShort(layout);
        if (cooling > 0) {
            text.append(", ").append(Component.translatable("turbine.mechanica.cooling_short", cooling, Math.round(100.0 * TurbinePerformance.coolingLimit(layout))));
        }
        if (tripped) {
            text.append(", ").append(Component.translatable("turbine.mechanica.tripped"));
        } else if (!on || blocked) {
            text.append(", ").append(Component.translatable(on ? "electric.mechanica.device.redstone" : "electric.mechanica.device.off"));
        }
        return text;
    }

    private boolean stopped() {
        return wear.damaged() || protect && wear.worst() >= 0.95;
    }

    @Override
    public PanelView panel() {
        boolean ok = layout.valid();
        double omega = shaftState().omega();
        double out = Math.abs(shaftState().powerWatts());
        double rated = ok ? TurbinePerformance.shaftWatts(layout, head) : 0.0;
        java.util.List<Component> missing = new java.util.ArrayList<>();
        for (TurbineLayout.Problem p : layout.problems()) {
            missing.add(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                    : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
        }
        java.util.List<Component> alerts = new java.util.ArrayList<>();
        if (tripped) {
            alerts.add(Component.translatable("turbine.mechanica.tripped"));
        }
        if (ok && TurbinePerformance.coolingShort(layout) > 0) {
            alerts.add(Component.translatable("turbine.mechanica.cooling_short", TurbinePerformance.coolingShort(layout), Math.round(100.0 * TurbinePerformance.coolingLimit(layout))));
        }
        if (ok && layout.kind().steam() && boilers.isEmpty()) {
            alerts.add(Component.translatable("turbine.mechanica.no_boiler"));
        }
        if (ok && layout.kind() == TurbineKind.GAS && fuel.getStackInSlot(0).isEmpty() && fuelJoules <= 0.0) {
            alerts.add(Component.translatable("turbine.mechanica.no_fuel"));
        }
        if (ok && layout.kind() == TurbineKind.HYDRAULIC && head == 0) {
            alerts.add(Component.translatable("turbine.mechanica.head", 0));
        }
        if (wear.damaged()) {
            alerts.add(Component.translatable("panel.mechanica.damaged"));
        } else if (protect && wear.worst() >= 0.95) {
            alerts.add(Component.translatable("panel.mechanica.protect_stop"));
        }
        com.mechanica.api.machine.MachineState state = !ok ? com.mechanica.api.machine.MachineState.BLOCKED : wear.damaged() ? com.mechanica.api.machine.MachineState.DAMAGED
                : tripped ? com.mechanica.api.machine.MachineState.OVERLOADED : !on || blocked || stopped() ? com.mechanica.api.machine.MachineState.OFF
                : consumed > 0.0 ? com.mechanica.api.machine.MachineState.OPERATING : com.mechanica.api.machine.MachineState.IDLE;
        Component part = Component.translatable((layout.kind() == TurbineKind.STEAM_ENGINE ? TurbinePart.PISTON : TurbinePart.BLADES).translationKey());
        java.util.Map<TurbinePart, Integer> counts = new java.util.EnumMap<>(TurbinePart.class);
        layout.blocks().values().forEach(p -> counts.merge(p, 1, Integer::sum));
        return new PanelView(ok ? Component.translatable(layout.kind().translationKey()) : Component.translatable("block.mechanica.built_turbine"),
                ok ? Component.translatable("panel.mechanica.config.turbine", TurbinePerformance.capacity(layout, head).name(), layout.stages(), layout.working(),
                        Math.round(TurbinePerformance.rotorRpm(layout, omega))) : Component.translatable("panel.mechanica.incomplete"),
                state, on, (float) (Math.abs(omega) * 60.0 / (2.0 * Math.PI)), (float) (Math.abs(omega) > 0.1 ? out / Math.abs(omega) : 0.0), (float) out, (float) rated,
                (float) consumed, Float.NaN, Float.NaN, ok ? (float) (TurbinePerformance.efficiency(layout) * wear.factor()) : 0.0F, rated > 0.0 ? (float) (out / rated) : 0.0F,
                (float) wear.worst(), PanelText.parts(counts, TurbinePart::translationKey), missing, alerts, PanelText.worn(wear, part), PanelView.POWER, (float) limit, 1.0F, 0, protect);
    }

    @Override
    public void command(Command command, double value) {
        switch (command) {
            case ON -> switchOn(true);
            case OFF -> switchOn(false);
            case START -> {
                switchOn(true);
                if (!TurbinePerformance.overspeed(shaftState().omega())) {
                    tripped = false;
                }
            }
            case POWER -> limit = Math.clamp(value, 0.0, 1.0);
            case PROTECT -> protect = value > 0.5;
            case SERVICE -> wear.service();
            default -> { }
        }
        setChanged();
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

    /** O regulador cuida do giro. */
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
        throw new UnsupportedOperationException("A turbina montada nao tem acelerador");
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("on", on);
        tag.putBoolean("tripped", tripped);
        tag.putDouble("fuel_joules", fuelJoules);
        tag.put("fuel", fuel.serializeNBT(registries));
        tag.putBoolean("protect", protect);
        tag.putDouble("limit", limit);
        PanelText.save(tag, "wear", wear);
        com.mechanica.structures.minecraft.BuiltVehicleEngine.write(tag, vehicleSize(), layout.coupling() == null ? null : layout.coupling().opposite());
        com.mechanica.structures.minecraft.BuiltVehicleEngine.writeFuel(tag, fuel, s -> layout.valid() && layout.kind() == TurbineKind.GAS ? canisterJoules(s) : 0.0);
    }

    /** A gas: o galao do controlador; a vapor queima o carvao do veiculo (a caldeira fica no chao). */
    private static double canisterJoules(ItemStack stack) {
        return stack.getItem() instanceof FuelCanisterItem canister ? canister.kind().heatingValueJPerKg() * FuelCanisterItem.KG : 0.0;
    }

    /** Num veiculo: a vapor e a gas queimam o combustivel do veiculo; a hidraulica nao tem queda d'agua andando. */
    private com.mechanica.structures.vehicle.EngineSize vehicleSize() {
        if (!layout.valid() || layout.kind() == TurbineKind.HYDRAULIC) {
            return null;
        }
        double mass = layout.blocks().values().stream().mapToDouble(TurbinePart::massKg).sum();
        boolean steam = layout.kind().steam();
        // a vapor: a caldeira e o ciclo deixam chegar ao eixo so uns 20% do que a turbina aproveita do vapor
        return com.mechanica.structures.vehicle.EngineSize.built(steam ? com.mechanica.structures.vehicle.EngineSize.Built.STEAM : com.mechanica.structures.vehicle.EngineSize.Built.GAS,
                TurbinePerformance.shaftWatts(layout, 0), mass, TurbinePerformance.efficiency(layout) * (steam ? 0.2 : 1.0), 0.0);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        on = !tag.contains("on") || tag.getBoolean("on");
        tripped = tag.getBoolean("tripped");
        fuelJoules = Math.max(0.0, tag.getDouble("fuel_joules"));
        if (tag.contains("fuel")) {
            fuel.deserializeNBT(registries, tag.getCompound("fuel"));
        }
        com.mechanica.structures.minecraft.BuiltVehicleEngine.readFuel(tag, fuel, BuiltTurbineBlockEntity::canisterJoules);
        protect = !tag.contains("protect") || tag.getBoolean("protect");
        limit = tag.contains("limit") ? Math.clamp(tag.getDouble("limit"), 0.0, 1.0) : 1.0;
        PanelText.load(tag, "wear", wear);
    }
}
