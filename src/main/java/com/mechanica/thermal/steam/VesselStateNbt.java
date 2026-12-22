package com.mechanica.thermal.steam;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link VesselState} em NBT (usar dentro de PersistentBlockEntity). */
public final class VesselStateNbt {
    private static final String MASS = "mass_kg";
    private static final String ENERGY = "energy_joules";
    private static final String RELIEF_OPEN = "relief_open";
    private static final String RUPTURED = "ruptured";

    private VesselStateNbt() {}

    public static void save(CompoundTag tag, String key, VesselState s) {
        CompoundTag t = new CompoundTag();
        t.putDouble(MASS, s.massKg());
        t.putDouble(ENERGY, s.energyJoules());
        t.putBoolean(RELIEF_OPEN, s.reliefOpen());
        t.putBoolean(RUPTURED, s.ruptured());
        tag.put(key, t);
    }

    public static VesselState load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado de vaso ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        if (!t.contains(MASS, Tag.TAG_DOUBLE) || !t.contains(ENERGY, Tag.TAG_DOUBLE)) {
            throw new DataCorruptionException("Campo de vaso ausente em '" + key + "'");
        }
        return VesselState.fromStored(t.getDouble(MASS), t.getDouble(ENERGY), t.getBoolean(RELIEF_OPEN), t.getBoolean(RUPTURED));
    }
}
