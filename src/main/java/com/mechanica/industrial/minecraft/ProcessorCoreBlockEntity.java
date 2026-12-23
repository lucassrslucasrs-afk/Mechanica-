package com.mechanica.industrial.minecraft;

import com.mechanica.api.machine.MachineCategory;
import com.mechanica.industrial.machine.MachineIssue;
import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.modular.ModularBlueprint;
import com.mechanica.industrial.modular.ModularLayout;
import com.mechanica.industrial.modular.ModularPerformance;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModMachineCategories;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Nucleo de processamento grande. A maquina pequena colocada dentro dele define o processo; os modulos definem o ritmo.
 */
public final class ProcessorCoreBlockEntity extends BatchMachineBlockEntity {
    private static final int HEAD_SLOT = ProcessKind.INPUT_SLOTS + ProcessKind.OUTPUT_SLOTS;

    private final ModularCore core = new ModularCore(ModularBlueprint.PROCESSOR);
    /** Giro dos modulos: o do proprio nucleo, se a montagem esta certa. */
    private final MotionSource rotors = new MotionSource() {
        @Override
        public double shaftRate() {
            return 0.0;
        }

        @Override
        public double workRate() {
            return core.layout().valid() ? Math.abs(ProcessorCoreBlockEntity.this.workRate()) : 0.0;
        }
    };
    /** Processo com que a ficha atual foi calculada; nulo = nenhum. */
    private ProcessKind configured;

    public ProcessorCoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.PROCESSOR_CORE.get(), pos, blockState, ProcessKind.CRUSHER.spec(), ProcessKind.CRUSHER.ratedOmega(),
                ProcessKind.INPUT_SLOTS, ProcessKind.OUTPUT_SLOTS, 1);
    }

    private static Optional<ProcessKind> kind(ItemStack head) {
        return head.getItem() instanceof BlockItem b && b.getBlock() instanceof ProcessingBlock p ? Optional.of(p.kind()) : Optional.empty();
    }

    private Optional<ProcessKind> kind() {
        return kind(items.getStackInSlot(HEAD_SLOT));
    }

    @Override
    protected void run(ServerLevel server) {
        boolean changed = core.refresh(server, worldPosition, rotors);
        ProcessKind now = kind().orElse(null);
        ModularLayout l = core.layout();
        if (l.valid() && now != null) {
            if (changed || now != configured) {
                configured = now;
                resize(ModularPerformance.processor(now, l), now.ratedOmega(), ModularPerformance.processorInertia(l));
            }
            super.run(server);
            return;
        }
        configured = null;
        idle(server);
        MachineIssue issue = MachineIssue.of(l.valid() ? MachineIssue.Kind.MISSING_COMPONENT : MachineIssue.Kind.BAD_STRUCTURE);
        setState(issue.state(), issue);
    }

    @Override
    List<Recipe> recipes() {
        return kind().map(k -> ProcessBook.of(level.registryAccess()).recipes(k)).orElse(List.of());
    }

    @Override
    MachineWork.Job job(Recipe recipe) {
        MachineWork.Job small = ProcessBook.of(level.registryAccess()).job(recipe.id());
        return new MachineWork.Job(small.id(), small.joules() * ModularPerformance.energyFactor(core.layout()), small.massKg(), small.strengthPascals());
    }

    // ---------- maquina interna ----------

    @Override
    boolean acceptsExtra(int index, ItemStack stack) {
        return kind(stack).isPresent();
    }

    @Override
    protected boolean holdsOne(int slot) {
        return slot == HEAD_SLOT;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        ItemStack old = items.getStackInSlot(HEAD_SLOT);
        if (kind(stack).isPresent()) {
            items.setStackInSlot(HEAD_SLOT, stack.copyWithCount(1));
            stack.consume(1, player);
            returnInputs(player); // material do processo anterior
            if (!old.isEmpty()) {
                player.getInventory().placeItemBackInInventory(old);
            }
            return true;
        }
        return super.useItem(stack, player);
    }

    @Override
    protected Component details() {
        var text = super.details().copy().append(" | ");
        kind().ifPresent(k -> text.append(items.getStackInSlot(HEAD_SLOT).getHoverName()).append(" | "));
        return text.append(core.describe());
    }

    @Override
    public MachineCategory category() {
        return ModMachineCategories.MECHANICAL_PROCESSING.get();
    }
}
