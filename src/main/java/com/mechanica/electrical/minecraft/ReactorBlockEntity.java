package com.mechanica.electrical.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.electrical.generator.ReactorOutput;
import com.mechanica.electrical.grid.WirePart;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Reator de plasma no mundo. O combustivel fica na camara ate virar eletricidade; quebrado, volta o po inteiro que sobrou. */
public final class ReactorBlockEntity extends WirePartBlockEntity implements Operable {
    /** Nome no NBT (J), tambem usado num veiculo montado. */
    public static final String FUEL = "reactor_joules";
    /** Um po de blaze vale tanto quanto 25 carvoes (J). */
    public static final double POWDER = 100.0e6;
    public static final double CAPACITY = 256.0 * POWDER;
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final double TICK_SECONDS = 0.05;

    private final ReactorOutput output = new ReactorOutput();
    private double fuel;
    private double watts;

    public ReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLASMA_REACTOR.get(), pos, state);
    }

    /** Energia de um item (J); zero se nao serve. */
    public static double energy(ItemStack stack) {
        return stack.is(Items.BLAZE_POWDER) ? POWDER : stack.is(Items.BLAZE_ROD) ? 2.0 * POWDER : 0.0;
    }

    /** @return energia que entrou (J); NaN se o item nao serve */
    public static double pour(double now, ItemStack stack, Player player) {
        double each = energy(stack);
        if (each == 0.0) {
            return Double.NaN;
        }
        int count = Math.max(0, (int) Math.min(stack.getCount(), Math.floor((CAPACITY - now) / each)));
        stack.consume(count, player);
        return count * each;
    }

    @Override
    protected WirePart part() {
        return WirePart.terminal(EnumSet.allOf(Face.class));
    }

    @Override
    protected void joined(LevelWires wires) {
        wires.setSource(worldPosition, output.source());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ReactorBlockEntity be) {
        if (!(level instanceof ServerLevel server) || be.hasUnreadableData()) {
            return;
        }
        LevelWires wires = LevelWires.get(server);
        be.watts = be.output.update(be.fuel > 0.0, wires.volts(pos), wires.amperes(pos));
        wires.setSource(pos, be.output.source());
        if (be.watts > 0.0) {
            be.fuel = Math.max(0.0, be.fuel - be.watts * TICK_SECONDS);
            be.setChanged();
        }
        if (state.getValue(ReactorBlock.LIT) != be.fuel > 0.0) {
            server.setBlock(pos, state.setValue(ReactorBlock.LIT, be.fuel > 0.0), Block.UPDATE_ALL);
        }
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        double added = hasUnreadableData() ? Double.NaN : pour(fuel, stack, player);
        if (Double.isNaN(added)) {
            return false;
        }
        fuel += added;
        setChanged();
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable("electric.mechanica.reactor", Math.round(100.0 * fuel / CAPACITY), Meter.number("%.1f", watts / 1000.0));
    }

    @Override
    public void dropContents() {
        int left = (int) Math.floor(fuel / POWDER + 1.0e-6);
        for (int stack = new ItemStack(Items.BLAZE_POWDER).getMaxStackSize(); left > 0; left -= stack) {
            Block.popResource(level, worldPosition, new ItemStack(Items.BLAZE_POWDER, Math.min(left, stack)));
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble(FUEL, fuel);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        fuel = Validate.inRange(tag.getDouble(FUEL), 0.0, CAPACITY, FUEL);
    }
}
