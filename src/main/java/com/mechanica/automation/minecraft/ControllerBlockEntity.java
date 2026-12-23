package com.mechanica.automation.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.api.sensor.IActuator;
import com.mechanica.automation.program.InputPort;
import com.mechanica.automation.program.OutputPort;
import com.mechanica.automation.program.ProgramException;
import com.mechanica.automation.program.ProgramParser;
import com.mechanica.automation.program.ProgramRun;
import com.mechanica.automation.sensor.QuantityFormat;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Controlador programavel. Clicar com um livro e pena carrega o programa escrito nele, sem gastar o livro. Mao vazia mostra
 * o estado; agachado reconhece os alarmes ou, sem alarme, liga e desliga.
 */
public final class ControllerBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int MAX_SIGNAL = 15;
    /** Ticks entre os avisos de que o tempo do estado andou, para o mundo salvar. */
    private static final int SAVE_INTERVAL = 20;
    private static final String PROGRAM = "program";
    private static final String RUNNING = "running";
    private static final String STATE = "state";
    private static final String TICKS = "ticks";
    private static final String ALARMS = "alarms";
    private static final String SEPARATOR = ",";

    private String text = "";
    /** Nulo sem programa. */
    private ProgramRun run;
    /** Erro do ultimo livro, ate ser mostrado. */
    private ProgramException refused;
    private final int[] signals = new int[Direction.values().length];
    /** Ultimo comando dado a cada atuador: so a mudanca e enviada. */
    private final Map<Face, Double> sent = new EnumMap<>(Face.class);

    public ControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONTROLLER.get(), pos, state);
    }

    /** Sinal de redstone que sai por um lado. */
    int output(Direction side) {
        return signals[side.ordinal()];
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ControllerBlockEntity be) {
        if (be.hasUnreadableData() || be.run == null) {
            return;
        }
        String before = be.run.state();
        int alarms = be.run.alarms().size();
        ControllerPorts ports = new ControllerPorts(level, pos);
        be.apply(be.run.tick(ports), ports);
        if (!before.equals(be.run.state()) || alarms != be.run.alarms().size() || be.run.ticks() % SAVE_INTERVAL == 1) {
            be.saveLater();
        }
        be.showLights();
    }

    private void apply(Map<OutputPort, Double> values, ControllerPorts ports) {
        boolean changed = false;
        for (Map.Entry<OutputPort, Double> e : values.entrySet()) {
            Face face = e.getKey().face();
            if (e.getKey().command()) {
                command(face, e.getValue(), ports.actuator(face));
            } else {
                int side = ControllerPorts.direction(face).ordinal();
                int signal = Math.clamp(Math.round(e.getValue()), 0, MAX_SIGNAL);
                changed |= signals[side] != signal;
                signals[side] = signal;
            }
        }
        if (changed) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    private void command(Face face, double value, IActuator actuator) {
        if (actuator == null) {
            sent.remove(face);
        } else if (!Double.valueOf(value).equals(sent.put(face, value))) {
            actuator.setSetpoint(QuantityFormat.fromFriendly(actuator.controlledQuantity(), value));
        }
    }

    /** Leva todas as saidas a zero, como um programa parado faria. */
    private void release() {
        if (run != null) {
            run.setRunning(false);
            ControllerPorts ports = new ControllerPorts(level, worldPosition);
            apply(run.tick(ports), ports);
        }
        sent.clear();
    }

    private void showLights() {
        BlockState now = getBlockState().setValue(ControllerBlock.LIT, run.isRunning())
                .setValue(ControllerBlock.TRIGGERED, inTrouble());
        if (now != getBlockState()) {
            level.setBlock(worldPosition, now, Block.UPDATE_ALL);
        }
    }

    // ---------- cliques ----------

    /** Livro com erro nao mexe no programa que ja estava rodando. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        WritableBookContent book = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
        if (book == null) {
            return false;
        }
        try {
            String written = book.getPages(false).collect(Collectors.joining("\n"));
            ProgramRun loaded = ProgramRun.start(ProgramParser.parse(written));
            release();
            text = written;
            run = loaded;
            refused = null;
            setChanged();
        } catch (ProgramException e) {
            refused = e;
        }
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        if (run != null) {
            if (run.alarms().isEmpty()) {
                run.setRunning(!run.isRunning());
            } else {
                run.acknowledge();
            }
            setChanged();
        }
        return report();
    }

    @Override
    public Component report() {
        if (refused != null) {
            ProgramException e = refused;
            refused = null;
            return Component.translatable("program.mechanica.refused", e.line(),
                    Component.translatable("program.mechanica.error." + e.kind().name().toLowerCase(Locale.ROOT), e.detail()));
        }
        return statusText();
    }

    /** Alarmes ativos. */
    List<String> alarms() {
        return run == null ? List.of() : run.alarms();
    }

    /** Alarme ativo ou porta faltando. */
    boolean inTrouble() {
        return run != null && (run.missing() != null || !run.alarms().isEmpty());
    }

    Component statusText() {
        if (run == null) {
            return Component.translatable("program.mechanica.none");
        }
        MutableComponent out = Component.translatable(run.isRunning() ? "program.mechanica.running" : "program.mechanica.stopped");
        if (!run.state().isEmpty()) {
            out.append(" | ").append(Component.translatable("program.mechanica.state", run.state(), String.format(Locale.ROOT, "%.0f", run.stateSeconds())));
        }
        if (run.missing() != null) {
            out.append(" | ").append(missing(run.missing()));
        }
        if (!run.alarms().isEmpty()) {
            out.append(" | ").append(Component.translatable("program.mechanica.alarms", String.join(", ", run.alarms())));
        }
        return out;
    }

    private static Component missing(Record port) {
        Face face = port instanceof InputPort in ? in.face() : ((OutputPort) port).face();
        Component what = port instanceof InputPort in
                ? Component.translatable("sensor.mechanica.quantity." + in.quantity().name().toLowerCase(Locale.ROOT))
                : Component.translatable("program.mechanica.actuator");
        return Component.translatable("program.mechanica.missing", what,
                Component.translatable("program.mechanica.side." + face.name().toLowerCase(Locale.ROOT)));
    }

    /** Retirado: nada fica ligado sem comando. */
    @Override
    public void dropContents() {
        release();
    }

    // ---------- persistencia ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        if (run != null) {
            tag.putString(PROGRAM, text);
            tag.putBoolean(RUNNING, run.isRunning());
            tag.putString(STATE, run.state());
            tag.putInt(TICKS, run.ticks());
            tag.putString(ALARMS, String.join(SEPARATOR, run.alarms()));
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        if (!tag.contains(PROGRAM)) {
            return;
        }
        String stored = tag.getString(PROGRAM);
        String alarms = tag.getString(ALARMS);
        try {
            run = ProgramRun.fromStored(ProgramParser.parse(stored), tag.getBoolean(RUNNING), tag.getString(STATE), tag.getInt(TICKS),
                    alarms.isEmpty() ? List.of() : List.of(alarms.split(SEPARATOR)));
            text = stored;
        } catch (ProgramException e) {
            throw new DataCorruptionException("Programa salvo invalido: " + e.getMessage());
        }
    }
}
