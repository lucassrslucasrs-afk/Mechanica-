package com.mechanica.electrical.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.electric.MotorDrive;
import com.mechanica.industrial.electric.MotorLayout;
import com.mechanica.industrial.electric.MotorPart;
import com.mechanica.industrial.electric.MotorPerformance;
import com.mechanica.industrial.minecraft.MotorOutputBlock;
import com.mechanica.industrial.minecraft.MotorOutputBlockEntity;
import com.mechanica.industrial.minecraft.MotorPartBlock;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Motor eletrico montado: refaz o reconhecimento a cada segundo, pede da rede o que o eixo precisa (ate o que os cabos
 * aguentam), aquece, desarma quando precisa e divide a forca igual entre o proprio eixo e as saidas extras.
 */
public final class BuiltMotorBlockEntity extends ShaftNodeBlockEntity implements IControllable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(3.0, 0.05);
    private static final int INTERVAL = 20;
    private static final int COUNT_TICKS = 10;
    private static final double TICK = 0.05;
    private static final double STEP = 0.01;

    private MotorLayout layout = MotorLayout.empty();
    private final MotorDrive drive = new MotorDrive();
    private boolean on = true;
    private boolean blocked;
    private double speed = 1.0;
    private int wait;
    private int cables = 1;
    private double asked;
    private double share;
    private int age;

    public BuiltMotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BUILT_MOTOR.get(), pos, state);
    }

    public MotorLayout layout() {
        return layout;
    }

    private TorqueSource torque() {
        return MotorPerformance.torque(layout, speed, MotorPerformance.shares(layout));
    }

    @Override
    protected NodeSpec nodeSpec() {
        double inertia = layout.valid() ? MotorPerformance.inertia(layout) : 8.0;
        return (layout.valid() ? NodeSpec.source(torque(), share, 1) : NodeSpec.passive()).withInertia(inertia).withFriction(BEARINGS);
    }

    @Override
    protected Set<Face> shaftEnds() {
        return endsFor(layout);
    }

    private Set<Face> endsFor(MotorLayout l) {
        return l.valid() && l.coupling() != null ? Set.of(l.coupling().opposite())
                : Set.of(LevelStructureView.toFace(getBlockState().getValue(BuiltMotorBlock.FACING).getOpposite()));
    }

    @Override
    protected void joined(ServerLevel server) {
        LevelWires.get(server).add(worldPosition, WirePart.terminal(EnumSet.allOf(Face.class)));
    }

    @Override
    protected void left(ServerLevel server) {
        LevelWires.get(server).remove(worldPosition);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BuiltMotorBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData()) {
            be.run(server, LevelWires.get(server));
        }
    }

    private void run(ServerLevel server, LevelWires wires) {
        age++;
        if (refresh(server)) {
            drop(wires);
            rejoin();
        }
        if (age % COUNT_TICKS == 0) {
            blocked = server.hasNeighborSignal(worldPosition);
            cables = countCables(server);
        }
        drive.update(layout, speed, on && !blocked, shaftState().omega(), wires.volts(worldPosition), cables, TICK);
        if (differs(drive.demand(), asked)) {
            asked = drive.demand();
            wires.setLoad(worldPosition, asked == 0.0 ? null : ElectricalLoad.constantPower(asked));
        }
        double served = asked == 0.0 ? 0.0 : wires.loadWatts(worldPosition);
        drive.heat(layout, served, TICK);
        double now = layout.valid() ? MotorDrive.useful(layout, speed, served) / MotorPerformance.shares(layout) : 0.0;
        boolean changed = differs(now, share);
        if (changed) {
            share = now;
            setShaftPower(share);
        }
        if (layout.valid() && (changed || age % COUNT_TICKS == 0)) {
            feedOutputs(server);
        }
    }

    private void feedOutputs(ServerLevel server) {
        TorqueSource source = torque();
        for (Map.Entry<GridPos, Face> o : layout.outputs().entrySet()) {
            BlockPos at = LevelStructureView.toBlockPos(o.getKey());
            if (server.isLoaded(at) && server.getBlockEntity(at) instanceof MotorOutputBlockEntity output) {
                output.feed(o.getValue(), source, share);
            }
        }
    }

    private void drop(LevelWires wires) {
        asked = 0.0;
        share = 0.0;
        wires.setLoad(worldPosition, null);
    }

    /** @return verdadeiro se o motor mudou */
    private boolean refresh(ServerLevel level) {
        if (wait-- > 0) {
            return false;
        }
        wait = INTERVAL - 1;
        Optional<MotorLayout> now = MotorLayout.scan(LevelStructureView.toGridPos(worldPosition), p -> {
            BlockPos at = LevelStructureView.toBlockPos(p);
            if (!level.isLoaded(at)) {
                return null;
            }
            Block block = level.getBlockState(at).getBlock();
            return block instanceof MotorPartBlock part ? Optional.of(MotorLayout.Cell.of(part.part()))
                    : block instanceof MotorOutputBlock ? Optional.of(MotorLayout.Cell.OUTPUT)
                    : block instanceof BuiltMotorBlock ? Optional.of(MotorLayout.Cell.CONTROLLER) : Optional.empty();
        });
        if (now.isEmpty() || now.get().equals(layout)) {
            return false;
        }
        layout = now.get();
        speed = layout.hasInverter() ? MotorPerformance.speed(layout, speed) : 1.0;
        return true;
    }

    private int countCables(ServerLevel server) {
        int n = 0;
        for (Direction d : Direction.values()) {
            BlockPos next = worldPosition.relative(d);
            if (server.isLoaded(next)) {
                BlockState state = server.getBlockState(next);
                n += state.getBlock() instanceof ElectricCableBlock && ElectricCableBlock.linked(state, d.getOpposite()) ? 1 : 0;
            }
        }
        return Math.max(1, n);
    }

    private static boolean differs(double now, double before) {
        return (now == 0.0) != (before == 0.0) || Math.abs(now - before) > STEP * Math.abs(before);
    }

    /** "Motor de inducao, M1, 36 kW a 1800 RPM, 191 N·m, 1 saida extra, 41 °C" ou o que falta. */
    public Component describe() {
        MutableComponent text = Component.empty();
        if (!layout.valid()) {
            String separator = "";
            for (MotorLayout.Problem p : layout.problems()) {
                text.append(separator).append(p.part() == null ? Component.translatable(p.kind().translationKey(), p.count())
                        : Component.translatable(p.kind().translationKey(), p.count(), Component.translatable(p.part().translationKey())));
                separator = ", ";
            }
            return text;
        }
        text.append(Component.translatable("motor.mechanica.recognized", Component.translatable(layout.kind().translationKey()), MotorPerformance.capacity(layout).name(),
                Math.round(MotorPerformance.watts(layout, speed) / 1000.0), Math.round(MotorPerformance.rpm(layout, speed)), Math.round(MotorPerformance.rotorTorque(layout)),
                layout.outputs().size(), Math.round(drive.kelvin() - 273.15)));
        if (drive.trip() != MotorDrive.Trip.NONE) {
            text.append(", ").append(Component.translatable(drive.trip().translationKey()));
        } else if (!on || blocked) {
            text.append(", ").append(Component.translatable(on ? "electric.mechanica.device.redstone" : "electric.mechanica.device.off"));
        }
        int fans = MotorPerformance.fansShort(layout);
        if (fans > 0) {
            text.append(", ").append(Component.translatable("motor.mechanica.fans_short", fans));
        }
        if (level instanceof ServerLevel server) {
            text.append(" | ").append(Meter.text(server, worldPosition));
        }
        return text;
    }

    public int count(MotorPart part) {
        return layout.count(part);
    }

    public MotorDrive.Trip trip() {
        return drive.trip();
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

    /** So com inversor: o ritmo e o giro, de 25% a 100%. */
    @Override
    public boolean canThrottle() {
        return layout.hasInverter();
    }

    @Override
    public double throttle() {
        return on ? speed : 0.0;
    }

    @Override
    public void setThrottle(double fraction) {
        double next = MotorPerformance.speed(layout, fraction);
        if (next != speed) {
            speed = next;
            setChanged();
            if (layout.valid()) {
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
        tag.putDouble("speed", speed);
        tag.putDouble("kelvin", drive.kelvin());
        tag.putString("trip", drive.trip().name());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        on = !tag.contains("on") || tag.getBoolean("on");
        speed = tag.contains("speed") ? Math.clamp(tag.getDouble("speed"), MotorPerformance.MIN_SPEED, 1.0) : 1.0;
        MotorDrive.Trip saved;
        try {
            saved = MotorDrive.Trip.valueOf(tag.getString("trip"));
        } catch (IllegalArgumentException e) {
            saved = MotorDrive.Trip.NONE;
        }
        drive.restore(tag.contains("kelvin") ? tag.getDouble("kelvin") : MotorPerformance.AIR_KELVIN, saved);
    }
}
