package com.mechanica.electrical.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.core.CoreDrive;
import com.mechanica.industrial.core.CoreKind;
import com.mechanica.industrial.core.CoreLayout;
import com.mechanica.industrial.core.CorePart;
import com.mechanica.industrial.core.CorePerformance;
import com.mechanica.industrial.minecraft.CorePartBlock;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.industrial.turbine.TurbinePerformance;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.electrical.SourceModel;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Nucleo energetico montado. A cada segundo refaz o reconhecimento. Ligado e com combustivel, entrega a potencia num eixo
 * (com o redutor e o regulador das turbinas montadas) ou, com transmissor, nos cabos, como uma fonte de 126 V que cai uns
 * 10% na potencia nominal. O combustivel gasto e o que a saida pediu, dividido pelo rendimento.
 */
public final class EnergyCoreBlockEntity extends ShaftNodeBlockEntity implements IControllable, com.mechanica.industrial.minecraft.IndustrialController {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(4.0, 0.08);
    private static final int INTERVAL = 20;
    private static final double TICK = 0.05;
    private static final double STEP = 0.02;
    private static final double EMF = 126.0;
    private static final double SAG = 0.1;

    private CoreLayout layout = CoreLayout.empty();
    private final CoreDrive drive = new CoreDrive();
    private boolean on = true;
    private boolean blocked;
    private double powerLevel = 1.0;
    private int wait;
    private double fuelJoules;
    private double inputWatts;
    private double delivered;
    private SourceModel source;
    private final com.mechanica.industrial.panel.PartWear wear = new com.mechanica.industrial.panel.PartWear();
    private boolean protect = true;
    private double burned;
    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public EnergyCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_CORE.get(), pos, state);
    }

    /** Combustivel de cada tipo de nucleo. */
    public static Item fuelOf(CoreKind kind) {
        return switch (kind) {
            case HYDROGEN -> ModItems.HYDROGEN_CYLINDER.get();
            case FLUX -> ModItems.FLUX_CELL.get();
            case AETHER -> ModItems.AETHER_ROD.get();
        };
    }

    public static boolean isFuel(ItemStack stack) {
        for (CoreKind k : CoreKind.values()) {
            if (stack.is(fuelOf(k))) {
                return true;
            }
        }
        return false;
    }

    public ItemStackHandler fuel() {
        return fuel;
    }

    public CoreLayout layout() {
        return layout;
    }

    public double delivered() {
        return delivered;
    }

    private boolean shaftOut() {
        return layout.valid() && !layout.electric();
    }

    private TorqueSource torque() {
        double input = Math.max(1.0, CorePerformance.inputWatts(layout, powerLevel));
        double eff = layout.kind().efficiency();
        double rated = eff * input / TurbinePerformance.ratedOmega();
        return new TorqueSource(2.0 * rated, 2.0 * TurbinePerformance.ratedOmega(), rated, eff, input);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return (shaftOut() ? NodeSpec.source(torque(), inputWatts, 1) : NodeSpec.passive()).withInertia(20.0).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return Set.of(LevelStructureView.toFace(getBlockState().getValue(EnergyCoreBlock.FACING).getOpposite()));
    }

    @Override
    protected void joined(ServerLevel server) {
        LevelWires.get(server).add(worldPosition, WirePart.terminal(EnumSet.allOf(Face.class)));
    }

    @Override
    protected void left(ServerLevel server) {
        LevelWires.get(server).remove(worldPosition);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EnergyCoreBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server, LevelWires.get(server));
        }
    }

    private void run(ServerLevel server, LevelWires wires) {
        if (wait-- <= 0) {
            wait = INTERVAL - 1;
            blocked = server.hasNeighborSignal(worldPosition);
            if (refresh(server)) {
                inputWatts = 0.0;
                setSource(wires, null);
                rejoin();
            }
        }
        boolean running = layout.valid() && on && !blocked && !drive.scrammed() && !stopped() && CorePerformance.inputWatts(layout, powerLevel) > 0.0 && hasFuel();
        double draw = 0.0;
        if (running && shaftOut()) {
            draw = burn(CorePerformance.inputWatts(layout, powerLevel) * TurbinePerformance.governor(shaftState().omega()));
            burned = draw;
            draw *= wear.factor(); // o que o desgaste perde vira calor
            delivered = Math.abs(shaftState().powerWatts());
        } else if (running) {
            double out = CorePerformance.inputWatts(layout, powerLevel) * layout.kind().efficiency() * Math.max(0.01, wear.factor());
            setSource(wires, new SourceModel(EMF, SAG * EMF * EMF / out));
            delivered = source == null ? 0.0 : Math.max(0.0, wires.volts(worldPosition) * wires.amperes(worldPosition));
            burned = burn(delivered / layout.kind().efficiency() / Math.max(0.01, wear.factor()));
        } else {
            setSource(wires, null);
            delivered = 0.0;
            burned = 0.0;
        }
        if (layout.valid()) {
            double heat = 0.5 + 0.5 * Math.max(1.0 - CorePerformance.coolingLimit(layout), drive.instability());
            wear.work(running, burned / Math.max(1.0, CorePerformance.inputWatts(layout, 1.0)), heat, TICK);
        }
        drive.update(layout, running, powerLevel, TICK);
        if ((draw == 0.0) != (inputWatts == 0.0) || Math.abs(draw - inputWatts) > STEP * inputWatts) {
            inputWatts = draw;
            setShaftPower(draw);
        }
    }

    private void setSource(LevelWires wires, SourceModel now) {
        if (now == null ? source != null : source == null || Math.abs(now.internalResistanceOhms() - source.internalResistanceOhms()) > STEP * source.internalResistanceOhms()) {
            source = now;
            wires.setSource(worldPosition, now);
        }
    }

    private boolean hasFuel() {
        return fuelJoules > 0.0 || fuel.getStackInSlot(0).is(fuelOf(layout.kind()));
    }

    /** Gasta do combustivel a potencia pedida, abrindo outro item quando acaba. @return a potencia que deu (W) */
    private double burn(double watts) {
        double need = watts * TICK;
        if (fuelJoules < need && fuel.getStackInSlot(0).is(fuelOf(layout.kind()))) {
            fuel.extractItem(0, 1, false);
            fuelJoules += layout.kind().joulesPerItem();
        }
        double used = Math.min(need, fuelJoules);
        fuelJoules -= used;
        setChanged();
        return used / TICK;
    }

    private boolean refresh(ServerLevel world) {
        java.util.Set<com.mechanica.structures.selection.GridPos> cores = new java.util.HashSet<>();
        Optional<CoreLayout> now = CoreLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!world.isLoaded(at)) {
                return null;
            }
            Block block = world.getBlockState(at).getBlock();
            if (block instanceof CorePartBlock part && part.part().core() != null) {
                cores.add(p);
            }
            return block instanceof CorePartBlock part ? Optional.of(Optional.of(part.part()))
                    : block instanceof EnergyCoreBlock ? Optional.of(Optional.empty()) : Optional.empty();
        });
        if (now.isPresent()) {
            wear.track(cores);
        }
        if (now.isEmpty() || now.get().equals(layout)) {
            return false;
        }
        if (layout.kind() != now.get().kind()) {
            fuelJoules = 0.0; // o que estava aberto era de outro tipo
        }
        layout = now.get();
        return true;
    }

    /** "Nucleo de fluxo, M3, 3 nucleos, 240 kW, saida no eixo" e, com monitoramento, instabilidade e combustivel. */
    public Component describe() {
        MutableComponent text = Component.empty();
        if (!layout.valid()) {
            String separator = "";
            for (CoreLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
                separator = ", ";
            }
            return text;
        }
        text.append(Component.translatable("core.mechanica.recognized", Component.translatable(layout.kind().translationKey()), CorePerformance.capacity(layout).name(),
                layout.cores(), Math.round(CorePerformance.outputWatts(layout) / 1000.0), Math.round(powerLevel * 100.0),
                Component.translatable(layout.electric() ? "core.mechanica.out.electric" : "core.mechanica.out.shaft"),
                String.format(Locale.ROOT, "%.1f", delivered / 1000.0)));
        int cooling = CorePerformance.coolingShort(layout);
        if (cooling > 0) {
            text.append(", ").append(Component.translatable("core.mechanica.cooling_short", cooling, Math.round(100.0 * CorePerformance.coolingLimit(layout))));
        }
        if (layout.kind().unstable() && layout.count(CorePart.STABILIZER) < CorePerformance.stabilizersNeeded(layout) * powerLevel) {
            text.append(", ").append(Component.translatable("core.mechanica.unstable"));
        }
        if (layout.count(CorePart.MONITOR) > 0) {
            text.append(", ").append(Component.translatable("core.mechanica.monitor", Math.round(drive.instability() * 100.0), fuel.getStackInSlot(0).getCount(),
                    Math.round(fuelJoules / Math.max(1.0, CorePerformance.inputWatts(layout, powerLevel)))));
        }
        if (!hasFuel()) {
            text.append(", ").append(Component.translatable("core.mechanica.no_fuel", Component.translatable(fuelOf(layout.kind()).getDescriptionId())));
        }
        if (drive.scrammed()) {
            text.append(", ").append(Component.translatable("core.mechanica.scram", Math.round(drive.scramLeft())));
        } else if (!on || blocked) {
            text.append(", ").append(Component.translatable(on ? "electric.mechanica.device.redstone" : "electric.mechanica.device.off"));
        }
        return text;
    }

    /** Os nucleos, aneis e ventiladores andam com o que o nucleo esta queimando. */
    @Override
    public double workRate() {
        return layout.valid() && burned > 0.0 ? 2.0 * burned / Math.max(1.0, CorePerformance.inputWatts(layout, 1.0)) : 0.0;
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.putAll(Meter.read(level, worldPosition));
        return out;
    }

    private boolean stopped() {
        return wear.damaged() || protect && (wear.worst() >= 0.95 || drive.instability() >= 0.9);
    }

    @Override
    public com.mechanica.industrial.minecraft.PanelView panel() {
        boolean ok = layout.valid();
        double omega = shaftState().omega();
        double rated = ok ? CorePerformance.outputWatts(layout) : 0.0;
        java.util.List<Component> missing = new java.util.ArrayList<>();
        for (CoreLayout.Problem p : layout.problems()) {
            missing.add(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                    : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
        }
        java.util.List<Component> alerts = new java.util.ArrayList<>();
        if (drive.scrammed()) {
            alerts.add(Component.translatable("core.mechanica.scram", Math.round(drive.scramLeft())));
        }
        if (ok && CorePerformance.coolingShort(layout) > 0) {
            alerts.add(Component.translatable("core.mechanica.cooling_short", CorePerformance.coolingShort(layout), Math.round(100.0 * CorePerformance.coolingLimit(layout))));
        }
        if (ok && layout.kind().unstable()) {
            alerts.add(Component.translatable("panel.mechanica.instability", Math.round(100.0 * drive.instability())));
        }
        if (ok && !hasFuel()) {
            alerts.add(Component.translatable("core.mechanica.no_fuel", Component.translatable(fuelOf(layout.kind()).getDescriptionId())));
        }
        if (wear.damaged()) {
            alerts.add(Component.translatable("panel.mechanica.damaged"));
        } else if (stopped()) {
            alerts.add(Component.translatable("panel.mechanica.protect_stop"));
        }
        com.mechanica.api.machine.MachineState state = !ok ? com.mechanica.api.machine.MachineState.BLOCKED : wear.damaged() ? com.mechanica.api.machine.MachineState.DAMAGED
                : drive.scrammed() ? com.mechanica.api.machine.MachineState.OVERHEATED : !on || blocked || stopped() ? com.mechanica.api.machine.MachineState.OFF
                : burned > 0.0 ? com.mechanica.api.machine.MachineState.OPERATING : com.mechanica.api.machine.MachineState.IDLE;
        return new com.mechanica.industrial.minecraft.PanelView(ok ? Component.translatable(layout.kind().translationKey()) : Component.translatable("block.mechanica.energy_core"),
                ok ? Component.translatable("panel.mechanica.config.core", CorePerformance.capacity(layout).name(), layout.cores(),
                        Component.translatable(layout.electric() ? "core.mechanica.out.electric" : "core.mechanica.out.shaft")) : Component.translatable("panel.mechanica.incomplete"),
                state, on, layout.electric() ? 0.0F : (float) (Math.abs(omega) * 60.0 / (2.0 * Math.PI)),
                !layout.electric() && Math.abs(omega) > 0.1 ? (float) (delivered / Math.abs(omega)) : 0.0F, (float) delivered, (float) rated, (float) burned, Float.NaN, Float.NaN,
                ok ? (float) (layout.kind().efficiency() * wear.factor()) : 0.0F, rated > 0.0 ? (float) (delivered / rated) : 0.0F, (float) wear.worst(),
                com.mechanica.industrial.minecraft.PanelText.parts(layout.parts(), CorePart::translationKey), missing, alerts,
                com.mechanica.industrial.minecraft.PanelText.worn(wear, Component.translatable("panel.mechanica.core_block")), com.mechanica.industrial.minecraft.PanelView.POWER,
                (float) powerLevel, 1.0F, 0, protect);
    }

    @Override
    public void command(Command command, double value) {
        switch (command) {
            case ON, START -> switchOn(true);
            case OFF -> switchOn(false);
            case POWER -> setThrottle(value);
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

    /** O nivel de potencia, de 10% a 100%. */
    @Override
    public boolean canThrottle() {
        return true;
    }

    @Override
    public double throttle() {
        return on ? powerLevel : 0.0;
    }

    @Override
    public void setThrottle(double fraction) {
        double next = Math.clamp(fraction, CorePerformance.MIN_LEVEL, 1.0);
        if (next != powerLevel) {
            powerLevel = next;
            setChanged();
            if (shaftOut()) {
                rejoin();
            }
        }
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("on", on);
        tag.putDouble("level", powerLevel);
        tag.putDouble("fuel_joules", fuelJoules);
        tag.putDouble("instability", drive.instability());
        tag.putDouble("scram", drive.scramLeft());
        tag.put("fuel", fuel.serializeNBT(registries));
        tag.putBoolean("protect", protect);
        com.mechanica.industrial.minecraft.PanelText.save(tag, "wear", wear);
        double mass = layout.parts().entrySet().stream().mapToDouble(e -> e.getValue() * (e.getKey().core() != null ? 150.0 : 90.0)).sum();
        com.mechanica.structures.minecraft.BuiltVehicleEngine.write(tag, layout.valid() && CorePerformance.outputWatts(layout) > 0.0 ? com.mechanica.structures.vehicle.EngineSize.built(
                com.mechanica.structures.vehicle.EngineSize.Built.CORE, CorePerformance.outputWatts(layout), mass, layout.kind().efficiency(), 0.0) : null,
                LevelStructureView.toFace(getBlockState().getValue(EnergyCoreBlock.FACING).getOpposite()));
        com.mechanica.structures.minecraft.BuiltVehicleEngine.writeFuel(tag, fuel, this::cellJoules);
    }

    /** Ao carregar ainda nao se sabe o tipo do nucleo: vale a energia do tipo de que o item e. */
    private static double anyCellJoules(net.minecraft.world.item.ItemStack stack) {
        for (CoreKind k : CoreKind.values()) {
            if (stack.is(fuelOf(k))) {
                return k.joulesPerItem();
            }
        }
        return 0.0;
    }

    /** Energia de uma celula, cilindro ou barra do tipo deste nucleo (J). */
    private double cellJoules(net.minecraft.world.item.ItemStack stack) {
        return layout.kind() != null && stack.is(fuelOf(layout.kind())) ? layout.kind().joulesPerItem() : 0.0;
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        on = !tag.contains("on") || tag.getBoolean("on");
        powerLevel = tag.contains("level") ? Math.clamp(tag.getDouble("level"), CorePerformance.MIN_LEVEL, 1.0) : 1.0;
        fuelJoules = Math.max(0.0, tag.getDouble("fuel_joules"));
        drive.restore(tag.getDouble("instability"), tag.getDouble("scram"));
        if (tag.contains("fuel")) {
            fuel.deserializeNBT(registries, tag.getCompound("fuel"));
        }
        protect = !tag.contains("protect") || tag.getBoolean("protect");
        com.mechanica.industrial.minecraft.PanelText.load(tag, "wear", wear);
        com.mechanica.structures.minecraft.BuiltVehicleEngine.readFuel(tag, fuel, EnergyCoreBlockEntity::anyCellJoules);
    }
}
