package com.mechanica.storage.minecraft;

import com.mechanica.config.ConfigLimits;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.data.validation.Validate;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.storage.bulk.BulkStore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Caixa a granel: muito de um item so. Clicar com um item guarda a pilha; mao vazia tira uma pilha; agachado trava ou
 * destrava o tipo.
 */
public final class BinBlockEntity extends StorageBlockEntity {
    private static final String SAMPLE = "sample";
    private static final String COUNT = "count";
    private static final String LOCKED = "locked";

    /** Mais do que a maior configuracao permite: um numero assim nao veio do jogo. */
    private static final long MAX_COUNT = (long) ConfigLimits.BIN_STACKS.max() * Item.ABSOLUTE_MAX_STACK_SIZE;

    /** O tipo e uma pilha de um item. */
    private final BulkStore<ItemStack> store = new BulkStore<>(ItemStack::isSameItemSameComponents);
    private final IItemHandler automation = new Access();
    private ItemStack shown = ItemStack.EMPTY;

    public BinBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_BIN.get(), pos, state);
    }

    IItemHandler automation() {
        return automation;
    }

    public Direction facing() {
        return getBlockState().getValue(StorageBlock.FACING);
    }

    /** Tipo guardado, para desenhar; vazio se nenhum. */
    public ItemStack sample() {
        return store.type() == null ? ItemStack.EMPTY : store.type();
    }

    boolean holds(ItemStack stack) {
        return store.type() != null && store.accepts(stack);
    }

    private static long capacity(ItemStack type) {
        return (long) settings().binStacks() * type.getMaxStackSize();
    }

    /** Um compartimento so, que pode passar de uma pilha. */
    private final class Access implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return store.count() == 0L ? ItemStack.EMPTY : store.type().copyWithCount((int) Math.min(store.count(), Integer.MAX_VALUE));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !isItemValid(slot, stack)) {
                return stack;
            }
            long in = Math.min(stack.getCount(), store.room(stack, capacity(stack)));
            if (in > 0L && !simulate) {
                store.insert(stack.copyWithCount(1), in, capacity(stack));
                changed();
            }
            return in == stack.getCount() ? ItemStack.EMPTY : in == 0L ? stack : stack.copyWithCount(stack.getCount() - (int) in);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || store.count() == 0L || hasUnreadableData()) {
                return ItemStack.EMPTY;
            }
            ItemStack type = store.type();
            int out = (int) Math.min(Math.min(amount, type.getMaxStackSize()), store.count());
            if (!simulate) {
                store.extract(out);
                changed();
            }
            return type.copyWithCount(out);
        }

        @Override
        public int getSlotLimit(int slot) {
            return (int) Math.min(capacity(sample()), Integer.MAX_VALUE);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !hasUnreadableData() && canStore(stack) && store.accepts(stack);
        }
    }

    private void changed() {
        contentsChanged();
        if (level != null && !level.isClientSide && !ItemStack.isSameItemSameComponents(shown, sample())) {
            shown = sample();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected double fillFraction() {
        return store.type() == null ? 0.0 : (double) store.count() / capacity(store.type());
    }

    @Override
    protected boolean contentsEmpty() {
        return store.type() == null;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        int moved = stack.getCount() - automation.insertItem(0, stack.copy(), false).getCount();
        stack.consume(moved, player);
        return moved > 0;
    }

    @Override
    public Component useEmptyHand(Player player) {
        ItemStack out = automation.extractItem(0, sample().getMaxStackSize(), false);
        if (!out.isEmpty()) {
            player.getInventory().placeItemBackInInventory(out);
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        store.setLocked(!store.isLocked());
        changed();
        return report();
    }

    @Override
    public Component report() {
        return store.type() == null ? Component.translatable("storage.mechanica.empty")
                : Component.translatable(store.isLocked() ? "storage.mechanica.bin.locked" : "storage.mechanica.bin",
                        store.type().getHoverName(), store.count(), capacity(store.type()));
    }

    // ---------- conteudo ----------

    @Override
    public void clearContent() {
        store.restore(null, 0L, false);
        changed();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return clientData(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStackHandler one = new ItemStackHandler(1);
        one.setStackInSlot(0, sample());
        InventoryData.save(one, tag, SAMPLE, registries);
        tag.putLong(COUNT, store.count());
        tag.putBoolean(LOCKED, store.isLocked());
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        ItemStackHandler one = new ItemStackHandler(1);
        InventoryData.load(one, tag, SAMPLE, registries);
        ItemStack sample = one.getStackInSlot(0);
        try {
            store.restore(sample.isEmpty() ? null : sample.copyWithCount(1), Validate.inRange(tag.getLong(COUNT), 0L, MAX_COUNT, COUNT), tag.getBoolean(LOCKED));
        } catch (IllegalArgumentException e) {
            throw new DataCorruptionException(e.getMessage());
        }
        shown = sample();
    }
}
