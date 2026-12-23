package com.mechanica.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Persistencia de inventarios (ItemStackHandler) dentro de um NBT de block entity. */
public final class InventoryData {
    /** Campo escrito por {@link ItemStackHandler}. */
    private static final String SIZE = "Size";

    private InventoryData() {}

    public static void save(ItemStackHandler handler, CompoundTag tag, String key, HolderLookup.Provider registries) {
        tag.put(key, handler.serializeNBT(registries));
    }

    /**
     * O tamanho salvo precisa ser o do bloco: o leitor do NeoForge redimensionaria o inventario para qualquer numero, inclusive
     * enorme ou pequeno demais.
     */
    public static void load(ItemStackHandler handler, CompoundTag tag, String key, HolderLookup.Provider registries)
            throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Inventario ausente ou invalido: '" + key + "'");
        }
        CompoundTag stored = tag.getCompound(key);
        int size = stored.contains(SIZE, Tag.TAG_INT) ? stored.getInt(SIZE) : handler.getSlots();
        if (size != handler.getSlots()) {
            throw new DataCorruptionException("Inventario '" + key + "' com " + size + " compartimentos; esperados " + handler.getSlots());
        }
        handler.deserializeNBT(registries, stored);
    }
}
