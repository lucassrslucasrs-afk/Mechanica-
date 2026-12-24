package com.mechanica.structures.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.VanillaFuels;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Tanque de carvao do motor. So gasta com o veiculo montado; ver {@link VehicleStores}. */
public final class VehicleEngineBlockEntity extends PersistentBlockEntity implements Operable {
    /** Energia guardada (J), o nome no NBT. */
    static final String FUEL = "fuel_joules";
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    private double fuel;

    public VehicleEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VEHICLE_ENGINE.get(), pos, state);
    }

    /** Energia que cabe (J); zero se nao e um motor. */
    static double capacity(BlockState state) {
        return state.getBlock() instanceof VehicleEngineBlock engine ? engine.size().tank() * FuelSpec.ofBurnTicks(FuelKind.CHARCOAL, 1600).energyJoules() : 0.0;
    }

    /** So carvao: quebrado, o motor devolve o que sobrou como carvao vegetal. */
    @Override
    public boolean useItem(ItemStack stack, Player player) {
        Optional<FuelSpec> spec = VanillaFuels.of(stack).filter(f -> f.kind() == FuelKind.COAL || f.kind() == FuelKind.CHARCOAL);
        if (spec.isEmpty() || hasUnreadableData()) {
            return false;
        }
        int count = (int) Math.min(stack.getCount(), Math.floor((capacity(getBlockState()) - fuel) / spec.get().energyJoules()));
        if (count > 0) {
            stack.consume(count, player);
            fuel += count * spec.get().energyJoules();
            setChanged();
        }
        return true;
    }

    @Override
    public Component useEmptyHand(Player player) {
        return report();
    }

    @Override
    public Component useSneaking(Player player) {
        return report();
    }

    @Override
    public Component report() {
        return Component.translatable("vehicle.mechanica.engine", Math.round(((VehicleEngineBlock) getBlockState().getBlock()).size().watts() / 1000.0), Math.round(100.0 * fuel / capacity(getBlockState())));
    }

    @Override
    public void dropContents() {
        double each = FuelSpec.ofBurnTicks(FuelKind.CHARCOAL, 1600).energyJoules();
        for (int left = (int) (fuel / each); left > 0; left -= Items.CHARCOAL.getDefaultMaxStackSize()) {
            Block.popResource(level, worldPosition, new ItemStack(Items.CHARCOAL, Math.min(left, Items.CHARCOAL.getDefaultMaxStackSize())));
        }
    }

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble(FUEL, fuel);
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        fuel = Validate.inRange(tag.getDouble(FUEL), 0.0, capacity(getBlockState()), FUEL);
    }
}
