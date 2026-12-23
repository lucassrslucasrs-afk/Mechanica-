package com.mechanica.fluid.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.minecraft.RedstoneInput;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.fluid.grid.PipePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Valvula. Vale o ultimo comando: mao, redstone ou controlador. */
public final class FluidValveBlockEntity extends PipePartBlockEntity implements Operable, IActuator {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double MAX_SIGNAL = 15.0;
    private static final String OPENING = "opening";

    private final RedstoneInput redstone = new RedstoneInput();
    private double opening = 1.0;

    public FluidValveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_VALVE.get(), pos, state);
    }

    @Override
    protected PipePart part() {
        return PipePart.valve(switch (getBlockState().getValue(FluidValveBlock.AXIS)) {
            case X -> Face.EAST;
            case Y -> Face.UP;
            case Z -> Face.SOUTH;
        });
    }

    @Override
    protected void join() {
        super.join();
        if (level instanceof ServerLevel server) {
            LevelPipes.get(server).setControl(worldPosition, opening);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, FluidValveBlockEntity be) {
        OptionalInt signal = be.redstone.poll(level, pos);
        if (signal.isPresent()) {
            be.setSetpoint(1.0 - signal.getAsInt() / MAX_SIGNAL);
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
        if (!Double.isFinite(requested)) {
            throw new IllegalArgumentException("Abertura invalida: " + requested);
        }
        opening = Math.clamp(requested, 0.0, 1.0);
        setChanged();
        if (level instanceof ServerLevel server) {
            LevelPipes.get(server).setControl(worldPosition, opening);
            BlockState shown = getBlockState().setValue(FluidValveBlock.OPEN, opening > 0.0);
            if (shown != getBlockState()) {
                server.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
            }
        }
        return opening;
    }

    @Override
    public Map<Quantity, Double> measurements() {
        Map<Quantity, Double> out = super.measurements();
        out.put(Quantity.POSITION, opening);
        return out;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    /** Girar o volante. */
    @Override
    public Component useEmptyHand(Player player) {
        setSetpoint(opening > 0.0 ? 0.0 : 1.0);
        return report();
    }

    /** So olha. */
    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        Component state = Component.translatable("fluid.mechanica.valve", Math.round(100.0 * opening));
        return level instanceof ServerLevel server ? state.copy().append(" | ").append(FluidPipeBlock.describe(server, worldPosition)) : state;
    }

    @Override
    public void dropContents() {}

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble(OPENING, opening);
        redstone.save(tag);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        opening = Validate.inRange(tag.getDouble(OPENING), 0.0, 1.0, OPENING);
        redstone.load(tag);
        if (level instanceof ServerLevel server) {
            LevelPipes.get(server).setControl(worldPosition, opening);
        }
    }
}
