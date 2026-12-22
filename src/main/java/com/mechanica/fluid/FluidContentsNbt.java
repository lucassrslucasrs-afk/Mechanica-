package com.mechanica.fluid;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link FluidContents} em NBT (usar dentro de PersistentBlockEntity). */
public final class FluidContentsNbt {
    private static final String MASS = "mass_kg";
    private static final String TEMPERATURE = "temperature_kelvin";

    private FluidContentsNbt() {}

    public static void save(CompoundTag tag, String key, FluidContents c) {
        CompoundTag t = new CompoundTag();
        t.putDouble(MASS, c.massKg());
        t.putDouble(TEMPERATURE, c.kelvin());
        tag.put(key, t);
    }

    public static FluidContents load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Conteudo de fluido ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        if (!t.contains(MASS, Tag.TAG_DOUBLE) || !t.contains(TEMPERATURE, Tag.TAG_DOUBLE)) {
            throw new DataCorruptionException("Campo de fluido ausente em '" + key + "'");
        }
        return FluidContents.fromStored(t.getDouble(MASS), t.getDouble(TEMPERATURE));
    }
}
