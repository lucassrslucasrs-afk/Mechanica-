package com.mechanica.structures.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.industrial.minecraft.ShaftNodeBlockEntity;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.registry.ModBlockEntities;
import com.mechanica.api.network.Face;
import com.mechanica.structures.vehicle.EngineSize;
import com.mechanica.thermal.combustion.FuelKind;
import com.mechanica.thermal.combustion.FuelSpec;
import com.mechanica.thermal.combustion.VanillaFuels;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Tanque de carvao do motor. Num veiculo montado, quem o gasta e {@link VehicleStores}. */
public class VehicleEngineBlockEntity extends ShaftNodeBlockEntity implements Operable {
    /** Energia guardada (J), o nome no NBT. */
    static final String FUEL = "fuel_joules";
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    private double fuel;

    public VehicleEngineBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.VEHICLE_ENGINE.get(), pos, state);
    }

    protected VehicleEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** So o tanque, sem motor. */
    public static VehicleEngineBlockEntity tank(BlockPos pos, BlockState state) {
        return new VehicleEngineBlockEntity(ModBlockEntities.FUEL_TANK.get(), pos, state);
    }

    @Override
    protected NodeSpec nodeSpec() {
        return NodeSpec.passive();
    }

    /** Fora de um veiculo este motor nao gira nada. */
    @Override
    protected Set<Face> shaftEnds() {
        return Set.of();
    }

    /** De 0 a 1. */
    final double fraction() {
        return fuel / capacity(getBlockState());
    }

    final boolean hasFuel() {
        return fuel > 0.0;
    }

    final void empty() {
        fuel = 0.0;
        setChanged();
    }

    /** Gasta do tanque; falso se nao tinha tudo. */
    final boolean burn(double joules) {
        boolean enough = fuel >= joules;
        fuel = enough ? fuel - joules : 0.0;
        saveLater();
        return enough;
    }

    /** Energia que cabe (J); zero se nao e um motor nem um tanque. */
    static double capacity(BlockState state) {
        if (state.getBlock() instanceof FuelTankBlock) {
            return FuelTankBlock.COALS * FuelSpec.ofBurnTicks(FuelKind.CHARCOAL, 1600).energyJoules();
        }
        return state.getBlock() instanceof VehicleEngineBlock engine && engine.complete(state) ? engine.size().tank() * FuelSpec.ofBurnTicks(FuelKind.CHARCOAL, 1600).energyJoules() : 0.0;
    }

    /**
     * Gasta da pilha os carvoes que cabem. So carvao: quebrado, o motor devolve o que sobrou como carvao vegetal.
     *
     * @return energia que entrou (J); NaN se o item nao serve
     */
    static double pour(BlockState state, double now, ItemStack stack, Player player) {
        Optional<FuelSpec> spec = fuel(stack);
        if (spec.isEmpty()) {
            return Double.NaN;
        }
        int count = Math.max(0, (int) Math.min(stack.getCount(), Math.floor((capacity(state) - now) / spec.get().energyJoules())));
        stack.consume(count, player);
        return count * spec.get().energyJoules();
    }

    private static Optional<FuelSpec> fuel(ItemStack stack) {
        return VanillaFuels.of(stack).filter(f -> f.kind() == FuelKind.COAL || f.kind() == FuelKind.CHARCOAL);
    }

    public static boolean isFuel(ItemStack stack) {
        return fuel(stack).isPresent();
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        double added = hasUnreadableData() ? Double.NaN : pour(getBlockState(), fuel, stack, player);
        if (Double.isNaN(added)) {
            return false;
        }
        if (added > 0.0) {
            fuel += added;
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
        if (!(getBlockState().getBlock() instanceof VehicleEngineBlock)) {
            return Component.translatable("vehicle.mechanica.fuel_tank", Math.round(100.0 * fraction()));
        }
        EngineSize size = ((VehicleEngineBlock) getBlockState().getBlock()).size();
        return Component.translatable("vehicle.mechanica.engine", Math.round(size.watts() / 1000.0), Math.round(100.0 * fuel / capacity(getBlockState())),
                Math.round(100.0 * size.efficiency()));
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
