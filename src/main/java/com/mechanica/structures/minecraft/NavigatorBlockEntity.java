package com.mechanica.structures.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Destino do piloto automatico. */
public final class NavigatorBlockEntity extends PersistentBlockEntity implements Operable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String TARGET = "target";
    private static final String DIMENSION = "dimension";

    private BlockPos target;
    private String dimension = "";

    public NavigatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NAVIGATOR.get(), pos, state);
    }

    /** Destino guardado nos dados de um bloco montado; nulo se nao ha um neste mundo. */
    static BlockPos target(BlockState state, CompoundTag data, Level level) {
        return state.getBlock() instanceof NavigatorBlock && data != null && data.contains(TARGET) && data.getString(DIMENSION).equals(level.dimension().location().toString())
                ? BlockPos.of(data.getLong(TARGET)) : null;
    }

    @Override
    public boolean useItem(ItemStack stack, Player player) {
        LodestoneTracker tracker = stack.is(Items.COMPASS) ? stack.get(DataComponents.LODESTONE_TRACKER) : null;
        if (tracker == null || tracker.target().isEmpty() || hasUnreadableData()) {
            return false;
        }
        GlobalPos to = tracker.target().get();
        target = to.pos();
        dimension = to.dimension().location().toString();
        setChanged();
        player.displayClientMessage(report(), true);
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
        return target == null ? Component.translatable("vehicle.mechanica.navigator.empty") : Component.translatable("vehicle.mechanica.navigator", target.getX(), target.getZ(),
                Math.round(Math.sqrt(worldPosition.distSqr(target.atY(worldPosition.getY())))));
    }

    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }

    @Override
    protected void writeData(CompoundTag tag, HolderLookup.Provider registries) {
        if (target != null) {
            tag.putLong(TARGET, target.asLong());
            tag.putString(DIMENSION, dimension);
        }
    }

    @Override
    protected void readData(CompoundTag tag, HolderLookup.Provider registries) throws DataCorruptionException {
        target = tag.contains(TARGET) ? BlockPos.of(tag.getLong(TARGET)) : null;
        dimension = tag.getString(DIMENSION);
    }
}
