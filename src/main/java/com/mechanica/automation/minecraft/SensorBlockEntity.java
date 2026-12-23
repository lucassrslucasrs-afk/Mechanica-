package com.mechanica.automation.minecraft;

import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.ISensor;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.automation.sensor.SensorSettings;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.util.Stagger;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sensor. Mao vazia mostra a leitura; agachado troca a grandeza; tocha de redstone troca o modo; po de redstone usa a
 * leitura atual como referencia. Nada e gasto.
 */
public final class SensorBlockEntity extends PersistentBlockEntity implements Operable, ISensor {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    /** Ticks entre leituras. */
    private static final int INTERVAL = 4;
    private static final String QUANTITY = "quantity";
    private static final String MODE = "mode";
    private static final String REFERENCE = "reference";

    /** Nulo ate haver o que medir: a primeira grandeza encontrada e escolhida sozinha. */
    private SensorSettings settings;
    private double reading = Double.NaN;
    private int wait;

    public SensorBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SENSOR.get(), pos, blockState);
        wait = Stagger.phase(pos.asLong(), INTERVAL);
    }

    private Map<Quantity, Double> available() {
        Direction facing = getBlockState().getValue(SensorBlock.FACING);
        return BlockReadings.of(level, worldPosition.relative(facing), facing.getOpposite());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SensorBlockEntity be) {
        if (!be.hasUnreadableData() && be.wait-- <= 0) {
            be.wait = INTERVAL - 1;
            be.sample();
        }
    }

    private void sample() {
        Map<Quantity, Double> all = available();
        if (settings == null && !all.isEmpty()) {
            settings = SensorSettings.defaults(all.keySet().iterator().next());
            setChanged();
        }
        reading = settings == null ? Double.NaN : all.getOrDefault(settings.quantity(), Double.NaN);
        int before = getBlockState().getValue(SensorBlock.POWER);
        int now = settings == null ? 0 : settings.signal(reading, before);
        if (now != before) {
            level.setBlock(worldPosition, getBlockState().setValue(SensorBlock.POWER, now), Block.UPDATE_ALL);
        }
    }

    // ---------- ISensor ----------

    @Override
    public Quantity quantity() {
        return settings == null ? Quantity.ITEM_COUNT : settings.quantity();
    }

    /** {@code NaN} se nao ha o que medir. */
    @Override
    public double read() {
        return reading;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (settings == null) {
            return false;
        }
        if (stack.is(Items.REDSTONE_TORCH)) {
            change(settings.withMode(settings.mode().next()));
        } else if (stack.is(Items.REDSTONE)) {
            sample();
            change(settings.calibrated(reading));
        } else {
            return false;
        }
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    /** Proxima grandeza que o bloco medido oferece. */
    @Override
    public Component useSneaking(Player player) {
        List<Quantity> all = List.copyOf(available().keySet());
        if (!all.isEmpty()) {
            int next = settings == null ? 0 : (all.indexOf(settings.quantity()) + 1) % all.size();
            change(SensorSettings.defaults(all.get(next)));
        }
        return report();
    }

    private void change(SensorSettings s) {
        settings = s;
        setChanged();
        sample();
    }

    @Override
    public Component report() {
        if (settings == null || Double.isNaN(reading)) {
            return Component.translatable("sensor.mechanica.nothing");
        }
        MutableComponent text = Component.translatable(key("quantity", settings.quantity().name())).append(": ").append(value(reading));
        return text.append(" | ").append(Component.translatable(key("mode", settings.mode().name()), value(settings.reference())))
                .append(" | ").append(Component.translatable("sensor.mechanica.signal", getBlockState().getValue(SensorBlock.POWER)));
    }

    private Component value(double v) {
        MachineState state = SensorSettings.stateOf(settings.quantity(), v);
        return state == null ? Component.literal(QuantityFormat.of(settings.quantity(), v))
                : Component.translatable("machine.mechanica.state." + state.name().toLowerCase(Locale.ROOT));
    }

    private static String key(String group, String name) {
        return "sensor.mechanica." + group + "." + name.toLowerCase(Locale.ROOT);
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
        if (settings != null) {
            tag.putString(QUANTITY, settings.quantity().name());
            tag.putString(MODE, settings.mode().name());
            tag.putDouble(REFERENCE, settings.reference());
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        settings = tag.contains(QUANTITY) ? SensorSettings.fromStored(tag.getString(QUANTITY), tag.getString(MODE), tag.getDouble(REFERENCE)) : null;
    }
}
