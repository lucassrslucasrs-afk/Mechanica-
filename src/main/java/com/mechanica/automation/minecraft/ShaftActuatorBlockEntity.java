package com.mechanica.automation.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.actuator.Positioner;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.Transmission;
import com.mechanica.physics.rotation.Rotation;
import com.mechanica.structures.minecraft.LevelStructureView;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Parte comum da embreagem e do variador: a posicao do mecanismo decide como a ponta de saida se liga. */
public abstract class ShaftActuatorBlockEntity extends ShaftNodeBlockEntity implements Operable, IActuator {
    private static final double TICK_SECONDS = 0.05;
    private static final NodeSpec SPEC = NodeSpec.passive().withInertia(4.0).withFriction(new Friction(2.0, 0.04));
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String POSITION = "position";
    private static final String TARGET = "target";

    private final RedstoneInput redstone = new RedstoneInput();
    private final double travelSeconds;
    private Positioner drive;

    protected ShaftActuatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, double start, double travelSeconds) {
        super(type, pos, state);
        this.travelSeconds = travelSeconds;
        this.drive = new Positioner(start, travelSeconds);
    }

    protected abstract Transmission transmission(double position);

    /** Posicao pedida por um sinal de redstone. */
    protected abstract double commandFor(int signal);

    /** Posicao pedida por um clique agachado. */
    protected abstract double nextByHand(double target);

    protected final double position() {
        return drive.position();
    }

    protected final double target() {
        return drive.target();
    }

    private Face output() {
        return LevelStructureView.toFace(getBlockState().getValue(ShaftActuatorBlock.FACING));
    }

    @Override
    protected NodeSpec nodeSpec() {
        return SPEC;
    }

    @Override
    protected Set<Face> shaftEnds() {
        return EnumSet.of(output(), output().opposite());
    }

    @Override
    protected Map<Face, Transmission> transmissions() {
        return Map.of(output(), transmission(position()));
    }

    /** Rotacao da ponta de saida; solta, ela acompanha o que estiver ligado nela. */
    @Override
    public double workRate() {
        Transmission t = transmission(position());
        if (t.engaged()) {
            return t.ratio() * shaftRate();
        }
        BlockPos out = worldPosition.relative(getBlockState().getValue(ShaftActuatorBlock.FACING));
        return level.isLoaded(out) && level.getBlockEntity(out) instanceof ShaftNodeBlockEntity next
                && next.linked().contains(worldPosition) ? next.shaftRate() : 0.0;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ShaftActuatorBlockEntity be) {
        if (be.hasUnreadableData()) {
            return;
        }
        OptionalInt signal = be.redstone.poll(level, pos);
        if (signal.isPresent()) {
            be.setSetpoint(be.commandFor(signal.getAsInt()));
        }
        Transmission before = be.transmission(be.position());
        if (be.drive.advance(TICK_SECONDS)) {
            be.saveLater();
            if (!before.equals(be.transmission(be.position()))) {
                be.updateTransmissions();
            }
        }
    }

    // ---------- IActuator ----------

    @Override
    public Quantity controlledQuantity() {
        return Quantity.POSITION;
    }

    @Override
    public double minSetpoint() {
        return 0.0;
    }

    @Override
    public double maxSetpoint() {
        return 1.0;
    }

    @Override
    public double setSetpoint(double requested) {
        double accepted = drive.moveTo(requested);
        setChanged();
        return accepted;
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
        setSetpoint(nextByHand(target()));
        return report();
    }

    protected final String rpm(double ratio) {
        return String.format(Locale.ROOT, "%.0f", ratio * Rotation.radPerSecondToRpm(Math.abs(shaftState().omega())));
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
        tag.putDouble(POSITION, position());
        tag.putDouble(TARGET, target());
        redstone.save(tag);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        Positioner loaded = new Positioner(Validate.inRange(tag.getDouble(POSITION), 0.0, 1.0, POSITION), travelSeconds);
        loaded.moveTo(Validate.inRange(tag.getDouble(TARGET), 0.0, 1.0, TARGET));
        drive = loaded;
        redstone.load(tag);
    }
}
