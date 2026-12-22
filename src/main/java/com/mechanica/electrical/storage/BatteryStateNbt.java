package com.mechanica.electrical.storage;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link BatteryState} em NBT (usar dentro de PersistentBlockEntity). */
public final class BatteryStateNbt {
    private static final String STORED = "stored_joules";
    private static final String TEMPERATURE = "temperature_kelvin";
    private static final String HEALTH = "health";
    private static final String THROUGHPUT = "throughput_joules";

    private BatteryStateNbt() {}

    public static void save(CompoundTag tag, String key, BatteryState s) {
        CompoundTag t = new CompoundTag();
        t.putDouble(STORED, s.storedJoules());
        t.putDouble(TEMPERATURE, s.temperatureKelvin());
        t.putDouble(HEALTH, s.health());
        t.putDouble(THROUGHPUT, s.throughputJoules());
        tag.put(key, t);
    }

    public static BatteryState load(CompoundTag tag, String key, BatterySpec spec) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado de bateria ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        for (String k : new String[] {STORED, TEMPERATURE, HEALTH, THROUGHPUT}) {
            if (!t.contains(k, Tag.TAG_DOUBLE)) {
                throw new DataCorruptionException("Campo de bateria ausente: '" + key + "." + k + "'");
            }
        }
        return BatteryState.fromStored(t.getDouble(STORED), t.getDouble(TEMPERATURE), t.getDouble(HEALTH),
                t.getDouble(THROUGHPUT), spec);
    }
}
