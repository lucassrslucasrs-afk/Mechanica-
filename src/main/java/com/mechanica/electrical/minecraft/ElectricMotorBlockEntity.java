package com.mechanica.electrical.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.motor.ElectricMotor;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Motor eletrico: gira com a potencia que a rede realmente entregou. */
public final class ElectricMotorBlockEntity extends RotaryMachineBlockEntity implements IControllable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double INERTIA = 15.0;
    private static final Friction BEARINGS = new Friction(3.0, 0.05);
    private static final double STEP = 0.01;
    private static final String ON = "on";

    private final ElectricMotor motor = new ElectricMotor();
    private boolean on = true;
    private boolean blocked;
    private double asked;
    private double inputWatts;

    public ElectricMotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIC_MOTOR.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.source(ElectricMotor.TORQUE, inputWatts, 1).withInertia(INERTIA).withFriction(BEARINGS);
    }

    @Override
    protected void run(ServerLevel server, LevelWires wires) {
        blocked = server.hasNeighborSignal(worldPosition);
        motor.update(on && !blocked, shaftState().omega(), wires.volts(worldPosition));
        if (differs(motor.demand(), asked, STEP)) {
            asked = motor.demand();
            wires.setLoad(worldPosition, asked == 0.0 ? null : ElectricalLoad.constantPower(asked));
        }
        double watts = ElectricMotor.useful(wires.loadWatts(worldPosition));
        if (differs(watts, inputWatts, STEP)) {
            inputWatts = watts;
            setShaftPower(watts);
        }
    }

    @Override
    protected Component describe() {
        if (!(level instanceof ServerLevel server)) {
            return Component.empty();
        }
        double volts = LevelWires.get(server).volts(worldPosition);
        String state = !on ? "off" : blocked ? "redstone" : volts == 0.0 ? "no_power" : volts < MainsVoltage.MIN ? "low" : volts > MainsVoltage.MAX ? "high" : "running";
        return Component.translatable("electric.mechanica.device." + state).append(" | ").append(Meter.text(server, worldPosition));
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
        throw new UnsupportedOperationException("O motor eletrico nao tem acelerador");
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(ON, on);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {
        on = tag.getBoolean(ON);
    }
}
