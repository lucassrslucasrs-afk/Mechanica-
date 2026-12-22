package com.mechanica.physics.body;

import com.mechanica.data.DataCorruptionException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Persistencia de {@link BodyState} em NBT, como lista de numeros. */
public final class BodyStateNbt {
    private BodyStateNbt() {}

    public static void save(CompoundTag tag, String key, BodyState state) {
        ListTag list = new ListTag();
        for (double v : state.toArray()) {
            list.add(DoubleTag.valueOf(v));
        }
        tag.put(key, list);
    }

    public static BodyState load(CompoundTag tag, String key) throws DataCorruptionException {
        ListTag list = tag.getList(key, Tag.TAG_DOUBLE);
        double[] v = new double[list.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = list.getDouble(i);
        }
        return BodyState.fromStored(v);
    }
}
