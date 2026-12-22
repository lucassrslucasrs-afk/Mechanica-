package com.mechanica.thermal;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link ThermalSnapshot} em NBT (usar dentro de PersistentBlockEntity). */
public final class ThermalSnapshotNbt {
    private static final String TEMPERATURE = "temperature_kelvin";
    private static final String SAVED_AT = "saved_at_seconds";

    private ThermalSnapshotNbt() {}

    public static void save(CompoundTag tag, String key, ThermalSnapshot s) {
        CompoundTag t = new CompoundTag();
        t.putDouble(TEMPERATURE, s.temperatureKelvin());
        t.putDouble(SAVED_AT, s.savedAtSeconds());
        tag.put(key, t);
    }

    public static ThermalSnapshot load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado termico ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        if (!t.contains(TEMPERATURE, Tag.TAG_DOUBLE) || !t.contains(SAVED_AT, Tag.TAG_DOUBLE)) {
            throw new DataCorruptionException("Campo termico ausente em '" + key + "'");
        }
        return ThermalSnapshot.fromStored(t.getDouble(TEMPERATURE), t.getDouble(SAVED_AT));
    }
}
