package com.mechanica.structures.minecraft;

import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Itens do porta-malas ou de uma cacamba, no mesmo formato dos baus do jogo. Montado, quem os mostra e {@link VehicleTrunks}. */
public final class TrunkBlockEntity extends BaseContainerBlockEntity {
    static final int SLOTS = 27;

    private NonNullList<ItemStack> items;

    public TrunkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TRUNK.get(), pos, state);
        items = NonNullList.withSize(slots(state), ItemStack.EMPTY);
    }

    static int slots(BlockState state) {
        return state.getBlock() instanceof Stowage s ? s.slots() : SLOTS;
    }

    /** Uma tela de bau com uma ou tres fileiras. */
    static AbstractContainerMenu menu(int id, Inventory inventory, Container items) {
        return items.getContainerSize() == SLOTS ? ChestMenu.threeRows(id, inventory, items) : new ChestMenu(MenuType.GENERIC_9x1, id, inventory, items, 1);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        BlockState state = getBlockState();
        if (level != null && !level.isClientSide && state.getBlock() instanceof BucketBlock && state.getValue(BucketBlock.FILLED) == isEmpty()) {
            level.setBlock(worldPosition, state.setValue(BucketBlock.FILLED, !isEmpty()), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> now) {
        items = now;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return menu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return slots(getBlockState());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(slots(getBlockState()), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }
}
