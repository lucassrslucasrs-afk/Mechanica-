package com.mechanica.storage.minecraft;

import com.mechanica.config.MechanicaConfig;
import com.mechanica.config.StorageSettings;
import com.mechanica.data.Owner;
import com.mechanica.data.PersistentBlockEntity;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.industrial.minecraft.Operable;
import com.mechanica.registry.ModDataComponents;
import com.mechanica.storage.bulk.ComparatorScale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Parte comum do armazenamento: o conteudo vira parte do item ao retirar o bloco, e volta ao coloca-lo. */
public abstract class StorageBlockEntity extends PersistentBlockEntity implements Operable, Clearable {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();

    protected StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected static StorageSettings settings() {
        return MechanicaConfig.serverSettings().storage();
    }

    /** De 0 a 1; acima de 1 se a capacidade diminuiu depois. */
    protected abstract double fillFraction();

    /** Nada guardado nem reservado. */
    protected abstract boolean contentsEmpty();

    /** Dados ilegiveis contam como conteudo: tambem vao junto com o item. */
    final boolean isVacant() {
        return !hasUnreadableData() && contentsEmpty();
    }

    /** Um item que ja carrega outros nao entra: senao o tamanho do mundo salvo nao teria limite. */
    static boolean canStore(ItemStack stack) {
        return !stack.has(ModDataComponents.STORED.get()) && stack.getItem().canFitInsideContainerItems();
    }

    /** Salva e atualiza o medidor. */
    protected final void contentsChanged() {
        setChanged();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState now = getBlockState().setValue(StorageBlock.FILL, ComparatorScale.scaled(fillFraction(), StorageBlock.MAX_FILL));
        if (now != getBlockState()) {
            level.setBlock(worldPosition, now, Block.UPDATE_ALL);
        }
    }

    // ---------- item ----------

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (level != null && !isVacant()) {
            components.set(ModDataComponents.STORED.get(), CustomData.of(Owner.strip(saveCustomOnly(level.registryAccess()))));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CustomData stored = input.get(ModDataComponents.STORED.get());
        if (stored != null && level != null) {
            loadCustomOnly(stored.copyTag(), level.registryAccess());
            contentsChanged();
        }
    }

    /** Nada cai: o conteudo vai dentro do item. */
    @Override
    public void dropContents() {}

    @Override
    protected MigrationChain<CompoundTag> migrationChain() {
        return MIGRATIONS;
    }
}
