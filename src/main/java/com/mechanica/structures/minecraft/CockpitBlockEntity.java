package com.mechanica.structures.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Comando do veiculo e reserva de hidrogenio para os envelopes. */
public final class CockpitBlockEntity extends PersistentBlockEntity implements Operable {
    /** Hidrogenio guardado (kg), o nome no NBT. */
    static final String GAS = "hydrogen_kg";
    static final double CYLINDER_KG = 5.0;
    static final double CAPACITY = 128.0 * CYLINDER_KG;
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    private double gas;

    public CockpitBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COCKPIT.get(), pos, state);
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        if (!stack.is(ModItems.HYDROGEN_CYLINDER.get()) || hasUnreadableData()) {
            return false;
        }
        int count = (int) Math.min(stack.getCount(), Math.floor((CAPACITY - gas) / CYLINDER_KG));
        if (count > 0) {
            stack.consume(count, player);
            gas += count * CYLINDER_KG;
            setChanged();
        }
        return true;
    }

    /** Monta. Depois disso este bloco ja nao esta no mundo. */
    @Override
    public Component useEmptyHand(Player player) {
        return player instanceof ServerPlayer pilot ? VehicleAssembly.assemble(pilot, worldPosition) : report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable("vehicle.mechanica.gas", Math.round(gas), Math.round(CAPACITY));
    }

    @Override
    public void dropContents() {
        int left = (int) Math.floor(gas / CYLINDER_KG + 1.0e-6);
        int stack = ModItems.HYDROGEN_CYLINDER.get().getDefaultMaxStackSize();
        for (; left > 0; left -= stack) {
            Block.popResource(level, worldPosition, new ItemStack(ModItems.HYDROGEN_CYLINDER.get(), Math.min(left, stack)));
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble(GAS, gas);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        gas = Validate.inRange(tag.getDouble(GAS), 0.0, CAPACITY, GAS);
    }
}
