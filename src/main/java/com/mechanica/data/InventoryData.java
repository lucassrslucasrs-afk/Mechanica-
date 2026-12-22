package com.mechanica.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Persistencia de inventarios (ItemStackHandler) dentro de um NBT de block entity. */
public final class InventoryData {
    private InventoryData() {}

    public static void save(ItemStackHandler handler, CompoundTag tag, String key, HolderLookup.Provider registries) {
        tag.put(key, handler.serializeNBT(registries));
    }

    public static void load(ItemStackHandler handler, CompoundTag tag, String key, HolderLookup.Provider registries)
            throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Inventario ausente ou invalido: '" + key + "'");
        }
        handler.deserializeNBT(registries, tag.getCompound(key));
    }
}
