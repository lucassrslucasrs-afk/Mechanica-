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
import net.minecraft.server.powerLevel.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.powerLevel.Level;
import net.minecraft.world.powerLevel.block.Block;
import net.minecraft.world.powerLevel.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Nucleo energetico montado. A cada segundo refaz o reconhecimento. Ligado e com combustivel, entrega a potencia num eixo
 * (com o redutor e o regulador das turbinas montadas) ou, com transmissor, nos cabos, como uma fonte de 126 V que cai uns
 * 10% na potencia nominal. O combustivel gasto e o que a saida pediu, dividido pelo rendimento.
 */
public final class EnergyCoreBlockEntity extends ShaftNodeBlockEntity implements IControllable {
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
        boolean running = layout.valid() && on && !blocked && !drive.scrammed() && CorePerformance.inputWatts(layout, powerLevel) > 0.0 && hasFuel();
        double draw = 0.0;
        if (running && shaftOut()) {
            draw = burn(CorePerformance.inputWatts(layout, powerLevel) * TurbinePerformance.governor(shaftState().omega()));
            delivered = Math.abs(shaftState().powerWatts());
        } else if (running) {
            double out = CorePerformance.inputWatts(layout, powerLevel) * layout.kind().efficiency();
            setSource(wires, new SourceModel(EMF, SAG * EMF * EMF / out));
            delivered = source == null ? 0.0 : Math.max(0.0, wires.volts(worldPosition) * wires.amperes(worldPosition));
            burn(delivered / layout.kind().efficiency());
        } else {
            setSource(wires, null);
            delivered = 0.0;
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
        Optional<CoreLayout> now = CoreLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!world.isLoaded(at)) {
                return null;
            }
            Block block = world.getBlockState(at).getBlock();
            return block instanceof CorePartBlock part ? Optional.of(Optional.of(part.part()))
                    : block instanceof EnergyCoreBlock ? Optional.of(Optional.empty()) : Optional.empty();
        });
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

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.putAll(Meter.read(level, worldPosition));
        return out;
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
    }
}
