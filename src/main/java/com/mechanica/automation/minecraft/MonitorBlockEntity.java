package com.mechanica.automation.minecraft;

import com.mechanica.api.MechanicaCapabilities;
import com.mechanica.api.machine.IMachine;
import com.mechanica.api.machine.MachineState;
import com.mechanica.api.sensor.Quantity;
import com.mechanica.automation.monitor.EventLog;
import com.mechanica.automation.monitor.History;
import com.mechanica.automation.monitor.RateMeter;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.MachineBlockEntity;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.util.Stagger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Painel. Mao vazia abre a tela; agachado apaga o registro de problemas. */
public final class MonitorBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int TICKS_PER_SAMPLE = 20;
    private static final double SECONDS_PER_SAMPLE = 1.0;
    /** Dois minutos de grafico. */
    private static final int HISTORY_SAMPLES = 120;
    private static final int RATE_SAMPLES = 60;
    private static final String EVENTS = "events";
    private static final String STATE = "state";
    private static final String TICK = "tick";
    private static final String COUNT = "count";

    private final EventLog log = new EventLog();
    private History history = new History(HISTORY_SAMPLES);
    private RateMeter rate = new RateMeter(RATE_SAMPLES, SECONDS_PER_SAMPLE);
    /** Bloco que o historico descreve: se ele for trocado, comeca outro. */
    private Block watched;
    private int wait;

    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MONITOR.get(), pos, state);
        wait = Stagger.phase(pos.asLong(), TICKS_PER_SAMPLE);
    }

    private Direction facing() {
        return getBlockState().getValue(AttachedBlock.FACING);
    }

    private BlockPos target() {
        return worldPosition.relative(facing());
    }

    private Map<Quantity, Double> readings() {
        return BlockReadings.of(level, target(), facing().getOpposite());
    }

    /** Nulo se o bloco nao e uma maquina. */
    private IMachine machine() {
        return level.getCapability(MechanicaCapabilities.MACHINE, target(), facing().getOpposite());
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MonitorBlockEntity be) {
        if (!be.hasUnreadableData() && be.wait-- <= 0) {
            be.wait = TICKS_PER_SAMPLE - 1;
            if (level.isLoaded(be.target())) {
                be.sample();
            }
        }
    }

    private void sample() {
        Block block = level.getBlockState(target()).getBlock();
        if (block != watched) {
            watched = block;
            history = new History(HISTORY_SAMPLES);
            rate = new RateMeter(RATE_SAMPLES, SECONDS_PER_SAMPLE);
        }
        Map<Quantity, Double> now = readings();
        history.add(now);
        IMachine machine = machine();
        if (machine != null) {
            rate.add(machine.totals().jobs());
            if (log.observe(machine.state(), level.getGameTime())) {
                setChanged();
            }
        }
        BlockEntity target = level.getBlockEntity(target());
        boolean controller = target instanceof ControllerBlockEntity;
        BlockState lights = getBlockState().setValue(MonitorBlock.LIT, machine != null || controller || !now.isEmpty())
                .setValue(MonitorBlock.TRIGGERED, trouble(machine, target));
        if (lights != getBlockState()) {
            level.setBlock(worldPosition, lights, Block.UPDATE_ALL);
        }
    }

    private static boolean trouble(IMachine machine, BlockEntity target) {
        return machine != null && EventLog.isProblem(machine.state())
                || target instanceof ControllerBlockEntity c && c.inTrouble();
    }

    /** Tudo o que a tela mostra. @param wanted grandeza do grafico, ou nulo para a primeira que houver */
    MonitorView view(Quantity wanted) {
        boolean loaded = level.isLoaded(target());
        Map<Quantity, Double> now = loaded ? readings() : Map.of();
        IMachine machine = loaded ? machine() : null;
        BlockEntity block = loaded ? level.getBlockEntity(target()) : null;
        Block shown = loaded ? level.getBlockState(target()).getBlock() : getBlockState().getBlock();
        Component status = block instanceof MachineBlockEntity m ? m.statusText()
                : block instanceof ControllerBlockEntity c ? c.statusText()
                : Component.translatable(now.isEmpty() ? "monitor.mechanica.nothing" : "monitor.mechanica.reading");
        Quantity charted = wanted != null && now.containsKey(wanted) ? wanted : now.keySet().stream().findFirst().orElse(null);
        float[] series = charted == null ? new float[0] : history.series(charted);
        for (int i = 0; i < series.length; i++) {
            series[i] = (float) QuantityFormat.friendly(charted, series[i]);
        }
        double load = machine != null && now.containsKey(Quantity.POWER) && machine.requiredPowerWatts() > 0.0
                ? machine.currentPowerWatts() / machine.requiredPowerWatts() : Double.NaN;
        long time = level.getGameTime();
        List<EventLog.Event> ago = log.events().stream().map(e -> new EventLog.Event(e.state(), Math.max(0L, time - e.tick()), e.count())).toList();
        return new MonitorView(shown.getName(), status, trouble(machine, block), now, (float) load,
                machine == null ? null : machine.totals(), (float) rate.perMinute(),
                block instanceof ControllerBlockEntity c ? c.alarms() : List.of(), ago, charted, series);
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        if (player instanceof ServerPlayer viewer) {
            MonitorNetwork.open(viewer, this);
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        log.clear();
        setChanged();
        return Component.translatable("monitor.mechanica.cleared");
    }

    /** O resto esta na tela. */
    @Override
    public Component report() {
        return Component.empty();
    }

    /** Nao guarda itens. */
    @Override
    public void dropContents() {}

    // ---------- persistencia: so o registro; o grafico recomeca ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        List<EventLog.Event> events = log.events();
        tag.putInt(EVENTS, events.size());
        for (int i = 0; i < events.size(); i++) {
            CompoundTag e = new CompoundTag();
            e.putString(STATE, events.get(i).state().name());
            e.putLong(TICK, events.get(i).tick());
            e.putInt(COUNT, events.get(i).count());
            tag.put(EVENTS + i, e);
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        List<EventLog.Event> events = new ArrayList<>();
        for (int i = 0; i < Validate.inRange(tag.getInt(EVENTS), 0, EventLog.CAPACITY, EVENTS); i++) {
            CompoundTag e = tag.getCompound(EVENTS + i);
            try {
                events.add(new EventLog.Event(MachineState.valueOf(e.getString(STATE)), e.getLong(TICK), e.getInt(COUNT)));
            } catch (IllegalArgumentException bad) {
                throw new DataCorruptionException("Registro de painel invalido: " + bad.getMessage());
            }
        }
        log.restore(events);
    }
}
