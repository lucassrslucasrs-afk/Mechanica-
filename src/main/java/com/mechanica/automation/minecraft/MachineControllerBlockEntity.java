package com.mechanica.automation.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.machine.IControllable;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.IMeasurable;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.actuator.MachineDrive;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Acionador. Mao vazia mostra o estado; agachado troca o modo; po de redstone faz o regulador segurar a rotacao atual.
 */
public final class MachineControllerBlockEntity extends PersistentBlockEntity implements Operable, IActuator {
    private static final double TICK_SECONDS = 0.05;
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String MODE = "mode";
    private static final String SETPOINT = "setpoint";

    private final RedstoneInput redstone = new RedstoneInput();
    private MachineDrive drive = new MachineDrive();

    public MachineControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE_CONTROLLER.get(), pos, state);
    }

    /** Maquina em que esta preso, ou nulo. */
    private IControllable machine() {
        Direction facing = getBlockState().getValue(AttachedBlock.FACING);
        BlockPos target = worldPosition.relative(facing);
        return level.isLoaded(target) ? level.getCapability(MechanicaCapabilities.CONTROLLABLE, target, facing.getOpposite()) : null;
    }

    private double rpm() {
        Direction facing = getBlockState().getValue(AttachedBlock.FACING);
        IMeasurable m = level.getCapability(MechanicaCapabilities.MEASURABLE, worldPosition.relative(facing), facing.getOpposite());
        return m == null ? 0.0 : m.measurements().getOrDefault(Quantity.ROTATION_SPEED, 0.0);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MachineControllerBlockEntity be) {
        if (be.hasUnreadableData()) {
            return;
        }
        OptionalInt signal = be.redstone.poll(level, pos);
        if (signal.isPresent()) {
            be.drive.command(signal.getAsInt());
            be.saveLater();
        }
        IControllable machine = be.machine();
        if (machine != null) {
            be.drive.tick(machine, be.drive.mode() == MachineDrive.Mode.GOVERNOR ? be.rpm() : 0.0, TICK_SECONDS);
        }
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!stack.is(Items.REDSTONE) || drive.mode() != MachineDrive.Mode.GOVERNOR || machine() == null) {
            return false;
        }
        setSetpoint(rpm());
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        IControllable machine = machine();
        if (machine != null) {
            drive.nextMode(machine);
            setChanged();
        }
        return report();
    }

    @Override
    public Component report() {
        if (machine() == null) {
            return Component.translatable("actuator.mechanica.no_machine");
        }
        Component command = Double.isNaN(drive.setpoint()) ? Component.translatable("actuator.mechanica.no_command")
                : drive.mode() == MachineDrive.Mode.SWITCH
                        ? Component.translatable(drive.setpoint() >= 0.5 ? "machine.mechanica.switched_on" : "machine.mechanica.switched_off")
                        : Component.literal(QuantityFormat.of(drive.controlledQuantity(), drive.setpoint()));
        return Component.translatable("actuator.mechanica.mode." + drive.mode().name().toLowerCase(Locale.ROOT)).append(": ").append(command);
    }

    /** Retirado: a maquina volta ao ritmo cheio. */
    @Override
    public void dropContents() {
        IControllable machine = machine();
        if (machine != null) {
            drive.release(machine);
        }
    }

    // ---------- IActuator ----------

    @Override
    public Quantity controlledQuantity() {
        return drive.controlledQuantity();
    }

    @Override
    public double minSetpoint() {
        return drive.minSetpoint();
    }

    @Override
    public double maxSetpoint() {
        return drive.maxSetpoint();
    }

    @Override
    public double setSetpoint(double requested) {
        double accepted = drive.setSetpoint(requested);
        setChanged();
        return accepted;
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(MODE, drive.mode().name());
        if (!Double.isNaN(drive.setpoint())) {
            tag.putDouble(SETPOINT, drive.setpoint());
        }
        redstone.save(tag);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        drive = MachineDrive.fromStored(tag.getString(MODE), tag.contains(SETPOINT) ? tag.getDouble(SETPOINT) : Double.NaN);
        redstone.load(tag);
    }
}
