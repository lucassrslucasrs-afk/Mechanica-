package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.machine.Machine;
import com.mechanica.industrial.machine.MachineEnvironment;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineSpec;
import com.mechanica.industrial.machine.MachineStatus;
import com.mechanica.industrial.machine.MachineStep;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.machine.ShaftMachine;
import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.industrial.processing.ProcessInputs;
import com.mechanica.mechanical.Friction;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Maquina de eixo que transforma itens em lotes. Compartimentos: primeiro as entradas, depois as saidas, depois os que a
 * maquina quiser para si.
 */
public abstract class BatchMachineBlockEntity extends MachineBlockEntity {
    private static final double INERTIA = 10.0;
    private static final Friction BEARINGS = new Friction(3.0, 0.05);

    /**
     * Um lote possivel.
     *
     * @param products saidas prontas para copiar; {@code chances} na mesma ordem
     */
    record Recipe(String id, List<ProcessDefinition.Ingredient> inputs, List<ItemStack> products, List<Double> chances) {}

    private record Plan(Recipe recipe, int[] taken) {}

    private record InputSlot(ItemStack stack) implements ProcessInputs.Slot {
        @Override
        public int count() {
            return stack.getCount();
        }

        @Override
        public boolean matches(String item) {
            return ItemRefs.matches(stack, item);
        }
    }

    private final int inputs;
    private final int outputs;
    private MachineSpec spec;
    private double ratedOmega;
    private double inertia = INERTIA;
    private final Work work = new Work();
    private final IItemHandler automation;
    private ShaftMachine machine;
    private LoadProfile applied;
    private double progress;
    /** Lote que a entrada atual permite; nulo = procurar de novo. */
    private Optional<Plan> plan;
    /** Se os produtos desse lote cabem; nulo = conferir de novo. */
    private Boolean room;

    /** @param extra compartimentos proprios, depois das saidas */
    protected BatchMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState, MachineSpec spec, double ratedOmega,
                                      int inputs, int outputs, int extra) {
        super(type, pos, blockState, inputs + outputs + extra);
        this.inputs = inputs;
        this.outputs = outputs;
        this.spec = spec;
        this.ratedOmega = ratedOmega;
        this.automation = new InputOutputHandler(items, inputs, inputs + outputs);
        this.machine = new ShaftMachine(spec, ratedOmega, MachineStatus.fresh(settings().ambientTemperatureKelvin()));
    }

    // ---------- cada maquina ----------

    /** Lotes que esta maquina sabe fazer agora, em ordem de preferencia. */
    abstract List<Recipe> recipes();

    abstract MachineWork.Job job(Recipe recipe);

    /** Motivo proprio para recusar, ou vazio. */
    Optional<MachineIssue> refusal(Recipe recipe) {
        return Optional.empty();
    }

    /** Um lote terminou. */
    void finished(Recipe recipe) {}

    /** Itens aceitos nos compartimentos proprios. */
    boolean acceptsExtra(int index, ItemStack stack) {
        return false;
    }

    /** O que pode ser feito mudou. */
    final void replan() {
        plan = null;
        room = null;
    }

    // ---------- maquina ----------

    @Override
    protected Machine machine() {
        return machine.machine();
    }

    @Override
    protected void restore(MachineStatus status) {
        machine = new ShaftMachine(spec, ratedOmega, status);
        replan();
    }

    /** A maquina mudou de tamanho: guarda temperatura, desgaste e progresso, e entra de novo na rede. */
    final void resize(MachineSpec newSpec, double newRatedOmega, double newInertia) {
        spec = newSpec;
        ratedOmega = newRatedOmega;
        inertia = newInertia;
        restore(machine().status());
        rejoin();
    }

    /** Solta o eixo e deixa esfriar, sem trabalhar. */
    final void idle(ServerLevel server) {
        machine().operated(MachineEnvironment.simple(settings().ambientTemperatureKelvin(), settings().difficulty().wearMultiplier()), 0.0, 0.0,
                TICK_SECONDS);
        if (applied != null) {
            applied = null;
            LevelShafts.get(server).setLoad(worldPosition, null);
        }
    }

    @Override
    protected NodeSpec nodeSpec() {
        applied = null;
        return NodeSpec.passive().withInertia(inertia).withFriction(BEARINGS);
    }

    @Override
    protected void run(ServerLevel server) {
        MachineStep step = machine.tick(work, shaftState(), settings().ambientTemperatureKelvin(), settings().difficulty().wearMultiplier(), TICK_SECONDS);
        setState(step.state(), step.issue());
        progress = step.progress();
        if (!Objects.equals(machine.load(), applied)) {
            applied = machine.load();
            LevelShafts.get(server).setLoad(worldPosition, applied);
        }
        if (step.usedJoules() > 0.0) {
            saveLater();
        }
    }

    // ---------- lotes ----------

    private Optional<Plan> plan() {
        if (plan == null) {
            List<InputSlot> slots = IntStream.range(0, inputs).mapToObj(i -> new InputSlot(items.getStackInSlot(i))).toList();
            plan = Optional.empty();
            for (Recipe r : recipes()) {
                Optional<int[]> taken = ProcessInputs.plan(r.inputs(), slots);
                if (taken.isPresent()) {
                    plan = Optional.of(new Plan(r, taken.get()));
                    break;
                }
            }
        }
        return plan;
    }

    @Override
    protected void contentsChanged() {
        replan();
    }

    private ItemStack[] copyOutputs() {
        ItemStack[] out = new ItemStack[outputs];
        for (int i = 0; i < out.length; i++) {
            out[i] = items.getStackInSlot(inputs + i).copy();
        }
        return out;
    }

    private final class Work implements MachineWork {
        @Override
        public Optional<Job> next() {
            return plan().map(p -> job(p.recipe()));
        }

        @Override
        public Optional<MachineIssue> refusal(Job job) {
            return BatchMachineBlockEntity.this.refusal(plan().orElseThrow().recipe());
        }

        /** Exige lugar para tudo que PODE sair: o sorteio nao pode travar a maquina no fim. */
        @Override
        public boolean hasRoom(Job job) {
            if (room == null) {
                ItemStack[] out = copyOutputs();
                room = plan().orElseThrow().recipe().products().stream().allMatch(product -> store(out, product.copy()));
            }
            return room;
        }

        @Override
        public void complete(Job job) {
            Plan p = plan().orElseThrow();
            for (int i = 0; i < p.taken().length; i++) {
                ProductionBus.consumed(level, worldPosition, items.extractItem(i, p.taken()[i], false));
            }
            ItemStack[] out = copyOutputs();
            for (int i = 0; i < p.recipe().products().size(); i++) {
                double chance = p.recipe().chances().get(i);
                if (chance >= 1.0 || level.random.nextDouble() < chance) {
                    ProductionBus.produced(level, worldPosition, p.recipe().products().get(i));
                    store(out, p.recipe().products().get(i).copy());
                }
            }
            for (int i = 0; i < out.length; i++) {
                items.setStackInSlot(inputs + i, out[i]);
            }
            finished(p.recipe());
        }

        /** Guarda em {@code out}, juntando com pilhas iguais; falso se nao coube tudo. */
        private static boolean store(ItemStack[] out, ItemStack stack) {
            for (int pass = 0; pass < 2; pass++) { // primeiro completa pilhas, depois ocupa vazios
                for (int i = 0; i < out.length && !stack.isEmpty(); i++) {
                    if (out[i].isEmpty() && pass == 1) {
                        out[i] = stack.split(stack.getMaxStackSize());
                    } else if (!out[i].isEmpty() && ItemStack.isSameItemSameComponents(out[i], stack)) {
                        int moved = Math.min(stack.getCount(), out[i].getMaxStackSize() - out[i].getCount());
                        out[i].grow(moved);
                        stack.shrink(moved);
                    }
                }
            }
            return stack.isEmpty();
        }
    }

    // ---------- inventario ----------

    @Override
    protected final boolean accepts(int slot, ItemStack stack) {
        if (level == null) {
            return false;
        }
        if (slot >= inputs) {
            return slot >= inputs + outputs && acceptsExtra(slot - inputs - outputs, stack);
        }
        for (Recipe r : recipes()) {
            for (ProcessDefinition.Ingredient i : r.inputs()) {
                if (ItemRefs.matches(stack, i.item())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Mao vazia: pega os produtos e mostra o estado. */
    @Override
    public Component useEmptyHand(Player player) {
        give(inputs, inputs + outputs, player);
        return report();
    }

    /** Devolve ao jogador o que esta na entrada. */
    final void returnInputs(Player player) {
        give(0, inputs, player);
    }

    private void give(int from, int to, Player player) {
        for (int i = from; i < to; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                items.setStackInSlot(i, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(stack);
            }
        }
    }

    IItemHandler automation() {
        return automation;
    }

    @Override
    protected Component details() {
        return Component.translatable("machine.mechanica.progress", number("%.0f", 100.0 * progress));
    }
}
