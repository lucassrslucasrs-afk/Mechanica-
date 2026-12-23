package com.mechanica.storage.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.bulk.ComparatorScale;
import com.mechanica.storage.supply.Need;
import com.mechanica.storage.supply.SupplyPlanner;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.util.Stagger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Posto de abastecimento. Cada clique com itens pede essa quantidade a mais em estoque; tocha de redstone apaga os pedidos;
 * agachado muda a prioridade. Com redstone, para de pedir. Nao guarda nada: o que chega vai direto ao inventario em que
 * esta preso.
 */
public final class SupplyPostBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int RULES = 9;
    private static final int MAX_DESIRED = 4096;
    private static final int SIGNAL_TICKS = 20;
    private static final String ITEMS = "items";
    private static final String DESIRED = "desired";
    private static final String PRIORITY = "priority";

    /** Amostras dos itens pedidos; nao sao itens de verdade. */
    private final ItemStackHandler samples = new ItemStackHandler(RULES);
    private int[] desired = new int[RULES];
    private int priority = SupplyPlanner.NORMAL;
    private int signal;

    public SupplyPostBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUPPLY_POST.get(), pos, state);
    }

    /** Inventario em que esta preso, ou nulo. */
    private IItemHandler target() {
        Direction front = getBlockState().getValue(FacingBlock.FACING);
        return InventoryAccess.find(level, worldPosition.relative(front.getOpposite()), front, false);
    }

    static long count(IItemHandler handler, Item item) {
        long sum = 0L;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack held = handler.getStackInSlot(i);
            if (held.is(item)) {
                sum += held.getCount();
            }
        }
        return sum;
    }

    // ---------- para o expedidor e as esteiras ----------

    /** Um pedido por regra. @param moving pacotes nas esteiras, de todos os postos */
    List<Need<GridPos, Item>> needs(List<Cargo> moving, Map<GridPos, Integer> distances) {
        List<Need<GridPos, Item>> out = new ArrayList<>();
        IItemHandler target = target();
        if (target == null || hasUnreadableData() || level.getBestNeighborSignal(worldPosition) > 0) {
            return out;
        }
        GridPos here = LevelStructureView.toGridPos(worldPosition);
        for (int i = 0; i < RULES; i++) {
            if (desired[i] > 0) {
                Item item = samples.getStackInSlot(i).getItem();
                long coming = moving.stream().filter(c -> here.equals(c.destination()) && c.stack().is(item)).mapToLong(c -> c.stack().getCount()).sum();
                out.add(new Need<>(here, item, priority, desired[i], count(target, item), coming, distances.getOrDefault(here, 0)));
            }
        }
        return out;
    }

    /** Pedidos em aberto, sem olhar as esteiras. */
    List<Need<GridPos, Item>> openNeeds() {
        return SupplyPlanner.order(needs(List.of(), Map.of()));
    }

    /** So recebe o que foi mandado para ca; o que nao tem destino espera na esteira. */
    ItemStack accept(Cargo cargo, boolean simulate) {
        IItemHandler target = target();
        return target == null || !LevelStructureView.toGridPos(worldPosition).equals(cargo.destination()) ? cargo.stack()
                : ItemHandoff.insert(target, cargo.stack(), simulate);
    }

    // ---------- comparador ----------

    int signal() {
        return signal;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SupplyPostBlockEntity be) {
        if (Stagger.due(level.getGameTime(), SIGNAL_TICKS, pos.asLong())) {
            int now = ComparatorScale.signal(be.coverage());
            if (now != be.signal) {
                be.signal = now;
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
        }
    }

    /** Pior pedido, de 0 a 1: 1 = tudo em estoque. */
    private double coverage() {
        IItemHandler target = target();
        double worst = 1.0;
        boolean any = false;
        for (int i = 0; i < RULES; i++) {
            if (desired[i] > 0) {
                any = true;
                worst = Math.min(worst, target == null ? 0.0 : (double) count(target, samples.getStackInSlot(i).getItem()) / desired[i]);
            }
        }
        return any ? worst : 0.0;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.REDSTONE_TORCH)) {
            for (int i = 0; i < RULES; i++) {
                setRule(i, ItemStack.EMPTY, 0);
            }
            return true;
        }
        int free = -1;
        for (int i = RULES - 1; i >= 0; i--) {
            if (desired[i] == 0) {
                free = i;
            } else if (stack.is(samples.getStackInSlot(i).getItem())) {
                setRule(i, samples.getStackInSlot(i), Math.min(MAX_DESIRED, desired[i] + stack.getCount()));
                return true;
            }
        }
        if (free >= 0) {
            setRule(free, stack.copyWithCount(1), stack.getCount());
        }
        return free >= 0;
    }

    private void setRule(int i, ItemStack sample, int amount) {
        samples.setStackInSlot(i, sample);
        desired[i] = amount;
        setChanged();
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        priority = priority >= SupplyPlanner.LOWEST ? SupplyPlanner.HIGHEST : priority + 1;
        setChanged();
        return report();
    }

    @Override
    public Component report() {
        IItemHandler target = target();
        if (target == null) {
            return Component.translatable("supply.mechanica.post.detached");
        }
        MutableComponent text = Component.translatable("supply.mechanica.post.priority", priority);
        boolean any = false;
        for (int i = 0; i < RULES; i++) {
            if (desired[i] > 0) {
                any = true;
                text.append(" | ").append(Component.translatable("supply.mechanica.post.rule", samples.getStackInSlot(i).getHoverName(),
                        count(target, samples.getStackInSlot(i).getItem()), desired[i]));
            }
        }
        return any ? text : text.append(" | ").append(Component.translatable("supply.mechanica.post.empty"));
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
        InventoryData.save(samples, tag, ITEMS, registries);
        tag.putIntArray(DESIRED, desired);
        tag.putInt(PRIORITY, priority);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        InventoryData.load(samples, tag, ITEMS, registries);
        int[] amounts = tag.getIntArray(DESIRED);
        if (amounts.length != RULES) {
            throw new DataCorruptionException("Posto com " + amounts.length + " pedidos");
        }
        for (int i = 0; i < RULES; i++) {
            Validate.inRange(amounts[i], 0, MAX_DESIRED, DESIRED);
            if (samples.getStackInSlot(i).isEmpty()) {
                amounts[i] = 0; // o item era de um mod que saiu
            }
        }
        desired = amounts;
        priority = Validate.inRange(tag.getInt(PRIORITY), SupplyPlanner.HIGHEST, SupplyPlanner.LOWEST, PRIORITY);
    }
}
