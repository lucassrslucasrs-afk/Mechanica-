package com.mechanica.thermal.combustion;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link FireboxState} em NBT (usar dentro de PersistentBlockEntity). */
public final class FireboxStateNbt {
    private static final String KIND = "fuel_kind";
    private static final String REMAINING = "remaining_joules";
    private static final String CUT_OFF = "cut_off";

    private FireboxStateNbt() {}

    public static void save(CompoundTag tag, String key, FireboxState s) {
        CompoundTag t = new CompoundTag();
        t.putString(KIND, s.kind() == null ? "" : s.kind().name());
        t.putDouble(REMAINING, s.remainingJoules());
        t.putBoolean(CUT_OFF, s.cutOff());
        tag.put(key, t);
    }

    public static FireboxState load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado de fornalha ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        if (!t.contains(KIND, Tag.TAG_STRING) || !t.contains(REMAINING, Tag.TAG_DOUBLE)) {
            throw new DataCorruptionException("Campo de fornalha ausente em '" + key + "'");
        }
        return FireboxState.fromStored(t.getString(KIND), t.getDouble(REMAINING), t.getBoolean(CUT_OFF));
    }
}
