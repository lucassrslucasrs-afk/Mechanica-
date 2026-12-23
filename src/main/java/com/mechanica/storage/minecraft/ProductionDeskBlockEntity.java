package com.mechanica.storage.minecraft;

import com.mechanica.automation.monitor.RateMeter;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.MachineBlockEntity;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ProductionBus;
import com.mechanica.industrial.production.Activity;
import com.mechanica.industrial.production.ActivityMeter;
import com.mechanica.industrial.production.Diagnosis;
import com.mechanica.industrial.production.ItemLedger;
import com.mechanica.industrial.production.MachineGroup;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.supply.Need;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.util.Stagger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Mesa de producao. So observa: ouve o que as maquinas em volta gastam e fazem, e olha o estado delas uma vez por segundo.
 * Mao vazia abre a tela; agachado muda o alcance.
 */
public final class ProductionDeskBlockEntity extends PersistentBlockEntity implements Operable, ProductionBus.Listener {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final int[] RADII = {8, 16, 24, 32};
    private static final int TICKS_PER_SAMPLE = 20;
    /** Dois minutos de atividade por maquina. */
    private static final int ACTIVITY_SAMPLES = 120;
    /** Cinco minutos de consumo, em periodos de dez segundos, mais o que esta em andamento. */
    private static final int LEDGER_PERIODS = 31;
    private static final int LEDGER_SECONDS = 10;
    /** Autonomia, em minutos, que merece aviso. */
    private static final double SHORT_MINUTES = 5.0;
    private static final int CHUNK_BITS = 4;
    private static final String RADIUS = "radius";
    private static final String ITEMS = "items";
    private static final String CONSUMED = "consumed";
    private static final String PRODUCED = "produced";

    /** Acompanhamento de uma maquina. */
    private static final class Tracker {
        private final Block block;
        private final ActivityMeter activity = new ActivityMeter(ACTIVITY_SAMPLES);
        private final RateMeter jobs = new RateMeter(ACTIVITY_SAMPLES, 1.0);
        private Activity now = Activity.OFF;

        private Tracker(Block block) {
            this.block = block;
        }
    }

    private final ItemLedger<Item> ledger = new ItemLedger<>(LEDGER_PERIODS, LEDGER_SECONDS);
    private final Map<BlockPos, Tracker> trackers = new HashMap<>();
    /** Estoque dos itens acompanhados; nulo se nao ha armazem por perto. */
    private Map<Item, Long> stock;
    private List<Need<GridPos, Item>> needs = List.of();
    private int radius = RADII[1];
    private int samples;

    public ProductionDeskBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRODUCTION_DESK.get(), pos, state);
    }

    // ---------- escuta ----------

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            ProductionBus.listen(server, this);
        }
    }

    @Override
    public void setRemoved() {
        silence();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        silence();
        super.onChunkUnloaded();
    }

    private void silence() {
        if (level instanceof ServerLevel server) {
            ProductionBus.stop(server, this);
        }
    }

    private boolean covers(BlockPos p) {
        return Math.abs(p.getX() - worldPosition.getX()) <= radius && Math.abs(p.getY() - worldPosition.getY()) <= radius
                && Math.abs(p.getZ() - worldPosition.getZ()) <= radius;
    }

    @Override
    public void consumed(BlockPos machine, ItemStack stack) {
        if (covers(machine) && !hasUnreadableData()) {
            ledger.consumed(stack.getItem(), stack.getCount());
        }
    }

    @Override
    public void produced(BlockPos machine, ItemStack stack) {
        if (covers(machine) && !hasUnreadableData()) {
            ledger.produced(stack.getItem(), stack.getCount());
        }
    }

    // ---------- amostras ----------

    static void serverTick(Level level, BlockPos pos, BlockState state, ProductionDeskBlockEntity be) {
        if (level instanceof ServerLevel server && !be.hasUnreadableData() && Stagger.due(level.getGameTime(), TICKS_PER_SAMPLE, pos.asLong())) {
            be.sample(server);
        }
    }

    private void sample(ServerLevel server) {
        List<WarehouseBlockEntity> warehouses = new ArrayList<>();
        List<Need<GridPos, Item>> open = new ArrayList<>();
        Map<BlockPos, MachineBlockEntity> machines = new HashMap<>();
        for (BlockEntity be : around(server)) {
            if (be instanceof MachineBlockEntity machine) {
                machines.put(be.getBlockPos(), machine);
            } else if (be instanceof WarehouseBlockEntity warehouse) {
                warehouses.add(warehouse);
            } else if (be instanceof SupplyPostBlockEntity post) {
                open.addAll(post.openNeeds());
            }
        }
        trackers.keySet().retainAll(machines.keySet());
        machines.forEach((p, machine) -> {
            Block block = machine.getBlockState().getBlock();
            Tracker t = trackers.get(p);
            if (t == null || t.block != block) {
                t = new Tracker(block);
                trackers.put(p, t);
            }
            t.now = Activity.of(machine.state(), machine.issue());
            t.activity.add(t.now);
            t.jobs.add(machine.totals().jobs());
        });
        needs = open;
        stock = warehouses.isEmpty() ? null : count(warehouses);
        if (++samples % LEDGER_SECONDS == 0) {
            ledger.nextPeriod();
            setChanged();
        }
    }

    /** Block entities carregadas no alcance. */
    private List<BlockEntity> around(ServerLevel server) {
        List<BlockEntity> out = new ArrayList<>();
        for (int x = (worldPosition.getX() - radius) >> CHUNK_BITS; x <= (worldPosition.getX() + radius) >> CHUNK_BITS; x++) {
            for (int z = (worldPosition.getZ() - radius) >> CHUNK_BITS; z <= (worldPosition.getZ() + radius) >> CHUNK_BITS; z++) {
                if (server.hasChunk(x, z)) {
                    for (BlockEntity be : server.getChunk(x, z).getBlockEntities().values()) {
                        if (covers(be.getBlockPos())) {
                            out.add(be);
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Uma passada pelos armazens, somando so o que esta sendo acompanhado. */
    private Map<Item, Long> count(List<WarehouseBlockEntity> warehouses) {
        Map<Item, Long> out = new HashMap<>();
        ledger.items().forEach(item -> out.put(item, 0L));
        needs.forEach(n -> out.putIfAbsent(n.item(), 0L));
        for (WarehouseBlockEntity warehouse : warehouses) {
            IItemHandler handler = warehouse.automation();
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack held = handler.getStackInSlot(i);
                if (!held.isEmpty()) {
                    out.computeIfPresent(held.getItem(), (item, sum) -> sum + held.getCount());
                }
            }
        }
        return out;
    }

    // ---------- tela ----------

    ProductionView view() {
        List<MachineGroup<Block>> groups = groups();
        List<ProductionView.Resource> resources = new ArrayList<>();
        ledger.items().stream().sorted(Comparator.comparingDouble((Item i) -> ledger.consumedPerMinute(i) + ledger.producedPerMinute(i)).reversed()
                .thenComparing(i -> BuiltInRegistries.ITEM.getKey(i).toString())).forEach(item -> resources.add(resource(item)));
        List<ProductionView.Group> shown = groups.stream().map(g -> new ProductionView.Group(g.type().getName(), g.machines(), g.working(),
                (float) g.share(Activity.WORKING), (float) g.jobsPerMinute(), (float) g.capacityPerMinute())).toList();
        return new ProductionView(radius, trackers.size(), resources, shown, notices(groups));
    }

    private List<MachineGroup<Block>> groups() {
        Map<Block, List<MachineGroup.Sample>> byType = new LinkedHashMap<>();
        for (Tracker t : trackers.values()) {
            byType.computeIfAbsent(t.block, b -> new ArrayList<>()).add(new MachineGroup.Sample(t.now, t.activity, t.jobs.perMinute()));
        }
        List<MachineGroup<Block>> out = new ArrayList<>();
        byType.forEach((block, list) -> out.add(MachineGroup.of(block, list)));
        out.sort(Comparator.comparing((MachineGroup<Block> g) -> BuiltInRegistries.BLOCK.getKey(g.type()).toString()));
        return out;
    }

    private static Component name(Item item) {
        return new ItemStack(item, 1).getHoverName();
    }

    private ProductionView.Resource resource(Item item) {
        long have = stock == null ? ProductionView.NO_STOCK : stock.getOrDefault(item, 0L);
        ItemLedger.Totals t = ledger.totals(item);
        return new ProductionView.Resource(name(item), have, (float) ledger.consumedPerMinute(item), (float) ledger.producedPerMinute(item),
                t.consumed(), t.produced(), stock == null ? Float.NaN : (float) ledger.minutesLeft(item, have));
    }

    /** Gargalos, depois o que esta acabando, depois os postos sem estoque. */
    private List<ProductionView.Notice> notices(List<MachineGroup<Block>> groups) {
        List<ProductionView.Notice> out = new ArrayList<>();
        for (Diagnosis.Finding<Block> f : Diagnosis.of(groups)) {
            out.add(new ProductionView.Notice(Component.translatable("production.mechanica.finding." + f.kind().name().toLowerCase(Locale.ROOT),
                    f.type().getName(), Math.round(100.0 * f.share())), f.kind() != Diagnosis.Kind.AT_CAPACITY));
        }
        if (stock != null) {
            for (Item item : ledger.items()) {
                double minutes = ledger.minutesLeft(item, stock.getOrDefault(item, 0L));
                if (minutes < SHORT_MINUTES) {
                    out.add(new ProductionView.Notice(Component.translatable("production.mechanica.short", name(item),
                            String.format(Locale.ROOT, "%.1f", minutes)), true));
                }
            }
        }
        for (Need<GridPos, Item> n : needs) {
            boolean absent = stock != null && stock.getOrDefault(n.item(), 0L) == 0L;
            out.add(new ProductionView.Notice(absent
                    ? Component.translatable("production.mechanica.need.absent", name(n.item()), n.post().x(), n.post().y(), n.post().z())
                    : Component.translatable("production.mechanica.need", n.missing(), name(n.item()), n.post().x(), n.post().y(), n.post().z()), absent));
        }
        return out;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false;
    }

    @Override
    public Component useEmptyHand(Player player) {
        if (player instanceof ServerPlayer viewer) {
            ProductionNetwork.open(viewer, this);
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        int next = 0;
        while (next < RADII.length && RADII[next] <= radius) {
            next++;
        }
        radius = RADII[next % RADII.length];
        setChanged();
        return Component.translatable("production.mechanica.radius", radius);
    }

    @Override
    public Component report() {
        return Component.empty();
    }

    /** Nao guarda itens. */
    @Override
    public void dropContents() {}

    // ---------- persistencia: alcance e totais; os ritmos recomecam ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(RADIUS, radius);
        CompoundTag items = new CompoundTag();
        for (Item item : ledger.items()) {
            CompoundTag t = new CompoundTag();
            t.putLong(CONSUMED, ledger.totals(item).consumed());
            t.putLong(PRODUCED, ledger.totals(item).produced());
            items.put(BuiltInRegistries.ITEM.getKey(item).toString(), t);
        }
        tag.put(ITEMS, items);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        radius = Validate.inRange(tag.getInt(RADIUS), RADII[0], RADII[RADII.length - 1], RADIUS);
        CompoundTag items = tag.getCompound(ITEMS);
        ledger.clear();
        for (String id : items.getAllKeys()) {
            CompoundTag t = items.getCompound(id);
            try {
                ItemLedger.Totals totals = new ItemLedger.Totals(t.getLong(CONSUMED), t.getLong(PRODUCED));
                // item de um mod que saiu: o total dele deixa de interessar
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id)).ifPresent(item -> ledger.restore(item, totals));
            } catch (IllegalArgumentException e) {
                throw new DataCorruptionException(e.getMessage());
            }
        }
    }
}
