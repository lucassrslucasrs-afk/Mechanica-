package com.mechanica.electrical.minecraft;

import com.mechanica.api.machine.IControllable;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.electrical.ElectricalLoad;
import com.mechanica.electrical.grid.MainsVoltage;
import com.mechanica.electrical.motor.MotorDesign;
import com.mechanica.electrical.motor.MotorGovernor;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModSounds;
import com.mechanica.world.effect.Effects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Motor eletrico montado por pecas. Pronto e ligado, pede da rede o que o eixo precisar, ate o que os cabos aguentam. */
public final class AssembledMotorBlockEntity extends RotaryMachineBlockEntity implements IControllable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final Friction BEARINGS = new Friction(3.0, 0.05);
    private static final double INERTIA = 15.0;
    private static final double STEP = 0.01;
    /** Ticks entre contagens dos cabos. */
    private static final int COUNT_TICKS = 10;
    private static final String ON = "on";

    private final MotorGovernor governor = new MotorGovernor();
    private boolean on;
    private boolean blocked;
    private int cables;
    private double asked;
    private double inputWatts;

    public AssembledMotorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASSEMBLED_MOTOR.get(), pos, state);
    }

    private AssembledMotorBlock block() {
        return (AssembledMotorBlock) getBlockState().getBlock();
    }

    private MotorDesign design() {
        return block().design(getBlockState());
    }

    @Override
    protected NodeSpec nodeSpec() {
        MotorDesign design = design();
        return (design == null ? NodeSpec.passive() : NodeSpec.source(design.torque(), inputWatts, 1)).withInertia(INERTIA).withFriction(BEARINGS);
    }

    @Override
    protected void run(ServerLevel server, LevelWires wires) {
        MotorDesign design = design();
        if (design == null) {
            return;
        }
        if (server.getGameTime() % COUNT_TICKS == 0 || cables == 0) {
            blocked = server.hasNeighborSignal(worldPosition);
            cables = countCables(server);
        }
        governor.update(design, on && !blocked, shaftState().omega(), wires.volts(worldPosition), cables);
        if (differs(governor.demand(), asked, STEP)) {
            asked = governor.demand();
            wires.setLoad(worldPosition, asked == 0.0 ? null : ElectricalLoad.constantPower(asked));
        }
        double watts = MotorGovernor.useful(design, wires.loadWatts(worldPosition));
        if (differs(watts, inputWatts, STEP)) {
            inputWatts = watts;
            setShaftPower(watts);
        }
    }

    private int countCables(ServerLevel server) {
        int n = 0;
        for (Direction d : Direction.values()) {
            if (block().hasWireEnd(getBlockState(), d) && server.isLoaded(worldPosition.relative(d))) {
                BlockState next = server.getBlockState(worldPosition.relative(d));
                n += next.getBlock() instanceof ElectricCableBlock && ElectricCableBlock.linked(next, d.getOpposite()) ? 1 : 0;
            }
        }
        return Math.max(1, n);
    }

    // ---------- montagem ----------

    /** Encaixa as pecas se sao as da vez, na quantidade certa. */
    void install(ItemStack stack, Player player) {
        int step = getBlockState().getValue(AssembledMotorBlock.PARTS);
        if (step >= AssembledMotorBlock.COMPLETE) {
            return;
        }
        AssembledMotorBlock.Fitted rotor = AssembledMotorBlock.Fitted.of(stack);
        if (step == AssembledMotorBlock.ROTOR_STEP && rotor == null) {
            return;
        }
        ItemStack needed = block().pieces(step, rotor);
        if (stack.is(needed.getItem()) && stack.getCount() >= needed.getCount()) {
            stack.consume(needed.getCount(), player);
            BlockState next = getBlockState().setValue(AssembledMotorBlock.PARTS, step + 1);
            change(step == AssembledMotorBlock.ROTOR_STEP ? next.setValue(AssembledMotorBlock.ROTOR, rotor) : next, step + 1);
        }
    }

    Component takeOut(Player player) {
        int done = getBlockState().getValue(AssembledMotorBlock.PARTS);
        if (on && design() != null) {
            return Component.translatable("vehicle.mechanica.build.stop_first");
        }
        if (done > 0) {
            BlockState before = getBlockState();
            BlockState next = before.setValue(AssembledMotorBlock.PARTS, done - 1);
            change(done - 1 == AssembledMotorBlock.ROTOR_STEP ? next.setValue(AssembledMotorBlock.ROTOR, AssembledMotorBlock.Fitted.NONE) : next, done - 1);
            player.getInventory().placeItemBackInInventory(block().pieces(done - 1, before.getValue(AssembledMotorBlock.ROTOR)));
        }
        return report();
    }

    private void change(BlockState state, int count) {
        if (level instanceof ServerLevel server) {
            asked = 0.0;
            LevelWires.get(server).setLoad(worldPosition, null);
        }
        inputWatts = 0.0;
        level.setBlock(worldPosition, state, Block.UPDATE_ALL);
        rejoin();
        Effects.play(level, worldPosition, ModSounds.HOLD, 0.7F, 0.9F + 0.1F * count);
    }

    Component turnKey() {
        if (design() != null) {
            switchOn(!on);
            Effects.play(level, worldPosition, ModSounds.BREAKER, 0.5F, on ? 1.2F : 0.9F);
        }
        return report();
    }

    /** "30 kW, aproveita 95%, arranque de 4000 N·m". */
    static MutableComponent ratings(MotorDesign design) {
        return Component.translatable("electric.mechanica.build.ratings", Math.round(design.casing().watts() / 1000.0), Math.round(100.0 * design.rotor().efficiency()), Math.round(design.startTorque()));
    }

    Component report() {
        MotorDesign design = design();
        if (design == null) {
            int step = getBlockState().getValue(AssembledMotorBlock.PARTS);
            return Component.translatable("vehicle.mechanica.build", step, AssembledMotorBlock.COMPLETE, block().wanted(step));
        }
        return ratings(design).append(" · ").append(describe());
    }

    @Override
    protected Component describe() {
        if (!(level instanceof ServerLevel server) || design() == null) {
            return Component.empty();
        }
        double volts = LevelWires.get(server).volts(worldPosition);
        double common = MainsVoltage.onCommonScale(volts);
        String state = !on ? "off" : blocked ? "redstone" : volts == 0.0 ? "no_power" : common < MainsVoltage.MIN ? "low" : common > MainsVoltage.MAX ? "high" : "running";
        MutableComponent text = Component.translatable("electric.mechanica.device." + state).append(" · ").append(Meter.text(server, worldPosition));
        if (state.equals("running") && governor.demand() >= 0.97 * MotorGovernor.limit(design(), volts, cables) && governor.demand() < 0.97 * design().inputWatts()) {
            text.append(" · ").append(Component.translatable("electric.mechanica.build.cable_limit"));
        }
        return text;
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

    /** O controlador cuida disso. */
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
