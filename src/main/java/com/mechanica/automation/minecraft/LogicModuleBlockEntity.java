package com.mechanica.automation.minecraft;

import com.mechanica.automation.logic.LogicFunction;
import com.mechanica.automation.logic.LogicModule;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Modulo logico. Mao vazia mostra o estado; agachado troca a funcao; po de redstone aumenta o ajuste e tocha de redstone
 * diminui. Nada e gasto.
 */
public final class LogicModuleBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String FUNCTION = "function";
    private static final String ADJUSTMENT = "adjustment";
    private static final String ACTIVE = "active";
    private static final String COUNT = "count";
    private static final String BEFORE = "before";

    private LogicModule module = LogicModule.of(LogicFunction.ALL);

    public LogicModuleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOGIC_MODULE.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, LogicModuleBlockEntity be) {
        if (be.hasUnreadableData()) {
            return;
        }
        LogicModule.Memory before = be.module.memory();
        int out = be.module.tick(be.main(), be.side());
        if (!before.equals(be.module.memory())) {
            be.saveLater();
        }
        if (out != state.getValue(LogicModuleBlock.POWER) && state.getBlock() instanceof LogicModuleBlock block) {
            block.setOutput(level, pos, state, out);
        }
    }

    private Direction facing() {
        return getBlockState().getValue(LogicModuleBlock.FACING);
    }

    private int main() {
        return input(facing());
    }

    /** O mais forte dos dois lados. */
    private int side() {
        return Math.max(input(facing().getClockWise()), input(facing().getCounterClockWise()));
    }

    private int input(Direction side) {
        return RedstoneInput.strength(level, worldPosition, side);
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int change = stack.is(Items.REDSTONE) ? 1 : stack.is(Items.REDSTONE_TORCH) ? -1 : 0;
        if (change == 0) {
            return false;
        }
        module = module.adjusted(change);
        setChanged();
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    /** Proxima funcao, com a explicacao dela. */
    @Override
    public Component useSneaking(Player player) {
        module = LogicModule.of(module.function().next());
        setChanged();
        return name().append(": ").append(Component.translatable(key() + ".about"));
    }

    @Override
    public Component report() {
        MutableComponent text = name();
        switch (module.function().setting()) {
            case LEVEL -> text.append(" ").append(Component.translatable("logic.mechanica.level", module.adjustment()));
            case TIME -> text.append(" ").append(Component.translatable("logic.mechanica.time", String.format(Locale.ROOT, "%.1f", module.seconds())));
            case NONE -> { }
        }
        return text.append(" | ").append(Component.translatable("logic.mechanica.signals", main(), side(),
                getBlockState().getValue(LogicModuleBlock.POWER)));
    }

    private MutableComponent name() {
        return Component.translatable(key());
    }

    private String key() {
        return "logic.mechanica.function." + module.function().name().toLowerCase(Locale.ROOT);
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
        tag.putString(FUNCTION, module.function().name());
        tag.putInt(ADJUSTMENT, module.adjustment());
        tag.putBoolean(ACTIVE, module.memory().active());
        tag.putInt(COUNT, module.memory().count());
        tag.putBoolean(BEFORE, module.memory().before());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        module = LogicModule.fromStored(tag.getString(FUNCTION), tag.getInt(ADJUSTMENT),
                new LogicModule.Memory(tag.getBoolean(ACTIVE), tag.getInt(COUNT), tag.getBoolean(BEFORE)));
    }
}
