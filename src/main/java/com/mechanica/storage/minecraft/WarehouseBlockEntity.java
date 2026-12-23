package com.mechanica.storage.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.Ids;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.bulk.BlockCluster;
import com.mechanica.storage.bulk.ComparatorScale;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.util.Stagger;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Central do armazem. Nao guarda nada: cada item fica num bloco de verdade. Clicar com um item o guarda no
 * melhor lugar; mao vazia mostra o resumo; agachado organiza.
 */
public final class WarehouseBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    /** Blocos de fora do mod que tambem entram no armazem. */
    private static final TagKey<Block> STORAGE = TagKey.create(Registries.BLOCK, Ids.id("warehouse_storage"));
    /** Ticks em que a lista de blocos vale antes de procurar de novo. */
    private static final int SCAN_TICKS = 20;

    private final IItemHandler automation = new Current();
    private List<GridPos> members = List.of();
    private long scanned = Long.MIN_VALUE;
    private long resolved = Long.MIN_VALUE;
    private CombinedInventory inventory = new CombinedInventory(List.of());
    private int signal;

    public WarehouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WAREHOUSE.get(), pos, state);
    }

    IItemHandler automation() {
        return automation;
    }

    /** Contêineres, caixas e os blocos da tag {@link #STORAGE}, como baus e barris do jogo. */
    private boolean isMember(GridPos p) {
        BlockPos pos = ItemHandoff.toBlockPos(p);
        if (!level.isLoaded(pos)) {
            return false;
        }
        return level.getBlockEntity(pos) instanceof StorageBlockEntity s ? !(s instanceof TankBlockEntity) : level.getBlockState(pos).is(STORAGE);
    }

    /** Outra metade de um bau duplo, ou nulo. */
    private GridPos otherHalf(GridPos p) {
        BlockState state = level.getBlockState(ItemHandoff.toBlockPos(p));
        return state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE
                ? LevelStructureView.toGridPos(ItemHandoff.toBlockPos(p).relative(ChestBlock.getConnectedDirection(state))) : null;
    }

    /** Acha os blocos, no maximo uma vez por tick; um que sumiu nesse meio tempo e ignorado. */
    private CombinedInventory inventory() {
        long time = level.getGameTime();
        if (time == resolved) {
            return inventory;
        }
        resolved = time;
        if (scanned == Long.MIN_VALUE || time < scanned || time - scanned >= SCAN_TICKS) {
            scanned = time;
            members = BlockCluster.withoutSecondHalves(BlockCluster.around(LevelStructureView.toGridPos(worldPosition), this::isMember,
                    MechanicaConfig.serverSettings().storage().warehouseBlocks()), this::otherHalf);
        }
        List<CombinedInventory.Part> bins = new ArrayList<>();
        List<CombinedInventory.Part> others = new ArrayList<>();
        for (GridPos p : members) {
            BlockPos pos = ItemHandoff.toBlockPos(p);
            if (!isMember(p)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof BinBlockEntity bin) {
                bins.add(new CombinedInventory.Part(bin.automation(), bin::holds));
            } else {
                IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
                if (handler != null) {
                    others.add(new CombinedInventory.Part(handler, null));
                }
            }
        }
        bins.addAll(others);
        inventory = new CombinedInventory(bins);
        return inventory;
    }

    /** Sempre o inventario atual: quem guarda esta referencia nao fica com uma lista velha. */
    private final class Current implements IItemHandler {
        @Override
        public int getSlots() {
            return inventory().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory().getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory().insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return inventory().extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory().isItemValid(slot, stack);
        }
    }

    // ---------- comparador ----------

    int signal() {
        return signal;
    }

    /** Os itens mudam nos outros blocos, sem avisar a central. */
    static void serverTick(Level level, BlockPos pos, BlockState state, WarehouseBlockEntity be) {
        if (Stagger.due(level.getGameTime(), SCAN_TICKS, pos.asLong())) {
            int now = ComparatorScale.signal(be.inventory().fillFraction());
            if (now != be.signal) {
                be.signal = now;
                level.updateNeighbourForOutputSignal(pos, state.getBlock());
            }
        }
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int moved = stack.getCount() - inventory().store(stack.copy(), false).getCount();
        stack.consume(moved, player);
        return moved > 0;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        for (ItemStack left : inventory().organize(StorageBlockEntity::canStore, i -> BuiltInRegistries.ITEM.getKey(i.getItem()).toString())) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1.0, worldPosition.getZ(), left);
        }
        return Component.translatable("storage.mechanica.warehouse.organized");
    }

    @Override
    public Component report() {
        CombinedInventory all = inventory();
        return all.partCount() == 0 ? Component.translatable("storage.mechanica.warehouse.none")
                : Component.translatable("storage.mechanica.warehouse", all.partCount(), all.itemCount(), Math.round(100.0 * all.fillFraction()));
    }

    /** Nao guarda itens. */
    @Override
    public void dropContents() {}

    // ---------- persistencia: nada proprio ----------

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {}

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) {}
}
