package com.mechanica.materials.wear;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link WearState} em NBT (usar dentro de PersistentBlockEntity). */
public final class WearStateNbt {
    private static final String WEAR = "wear";
    private static final String FATIGUE = "fatigue";
    private static final String SECONDS = "operating_seconds";

    private WearStateNbt() {}

    public static void save(CompoundTag tag, String key, WearState state) {
        CompoundTag t = new CompoundTag();
        t.putDouble(WEAR, state.wear());
        t.putDouble(FATIGUE, state.fatigueDamage());
        t.putDouble(SECONDS, state.operatingSeconds());
        tag.put(key, t);
    }

    public static WearState load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Estado de desgaste ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        for (String k : new String[] {WEAR, FATIGUE, SECONDS}) {
            if (!t.contains(k, Tag.TAG_DOUBLE)) {
                throw new DataCorruptionException("Campo de desgaste ausente: '" + key + "." + k + "'");
            }
        }
        return WearState.fromStored(t.getDouble(WEAR), t.getDouble(FATIGUE), t.getDouble(SECONDS));
    }
}
