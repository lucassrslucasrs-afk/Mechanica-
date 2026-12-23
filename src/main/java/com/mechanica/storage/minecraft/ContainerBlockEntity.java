package com.mechanica.storage.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.InventoryData;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Contêiner: 54 compartimentos, com a janela de um bau duplo. */
public final class ContainerBlockEntity extends StorageBlockEntity {
    static final int SLOTS = 54;
    private static final String ITEMS = "items";

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !hasUnreadableData() && canStore(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            contentsChanged();
        }
    };

    public ContainerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONTAINER.get(), pos, state);
    }

    ItemStackHandler items() {
        return items;
    }

    /** Compartimentos ocupados, contando pilhas incompletas pela metade que tem. */
    @Override
    protected double fillFraction() {
        double sum = 0.0;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                sum += (double) stack.getCount() / stack.getMaxStackSize();
            }
        }
        return sum / items.getSlots();
    }

    @Override
    protected boolean contentsEmpty() {
        for (int i = 0; i < items.getSlots(); i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ---------- cliques ----------

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        return false; // qualquer clique abre
    }

    @Override
    public Component useEmptyHand(Player player) {
        if (!hasUnreadableData()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerMenu(id, inventory, this), getBlockState().getBlock().getName()));
        }
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return useEmptyHand(player);
    }

    @Override
    public Component report() {
        return Component.empty();
    }

    // ---------- conteudo ----------

    @Override
    public void clearContent() {
        for (int i = 0; i < items.getSlots(); i++) {
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        InventoryData.save(items, tag, ITEMS, registries);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        InventoryData.load(items, tag, ITEMS, registries);
    }
}
