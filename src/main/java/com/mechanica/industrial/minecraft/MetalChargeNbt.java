package com.mechanica.industrial.minecraft;

import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.validation.Validate;
import com.mechanica.industrial.metallurgy.MetalCharge;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Persistencia do conteudo de um {@link MetalCharge}. */
final class MetalChargeNbt {
    record Stored(double kelvin, Map<String, MetalCharge.Portion> contents) {}

    private static final String KELVIN = "kelvin";
    private static final String METALS = "metals";
    private static final String ID = "id";
    private static final String MASS = "kg";
    private static final String MELTED = "melted_kg";
    private static final double MAX_KELVIN = 1.0e5;
    private static final double MAX_KILOGRAMS = 1.0e6;

    private MetalChargeNbt() {}

    static void save(CompoundTag tag, String key, double kelvin, Map<String, MetalCharge.Portion> contents) {
        CompoundTag t = new CompoundTag();
        t.putDouble(KELVIN, kelvin);
        ListTag list = new ListTag();
        contents.forEach((id, p) -> {
            CompoundTag m = new CompoundTag();
            m.putString(ID, id);
            m.putDouble(MASS, p.kilograms());
            m.putDouble(MELTED, p.meltedKilograms());
            list.add(m);
        });
        t.put(METALS, list);
        tag.put(key, t);
    }

    static Stored load(CompoundTag tag, String key) throws DataCorruptionException {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            throw new DataCorruptionException("Metal ausente: '" + key + "'");
        }
        CompoundTag t = tag.getCompound(key);
        double kelvin = Validate.inRange(t.getDouble(KELVIN), 1.0e-6, MAX_KELVIN, KELVIN);
        Map<String, MetalCharge.Portion> contents = new TreeMap<>();
        ListTag list = t.getList(METALS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag m = list.getCompound(i);
            double mass = Validate.inRange(m.getDouble(MASS), 0.0, MAX_KILOGRAMS, MASS);
            contents.put(m.getString(ID), new MetalCharge.Portion(mass, Validate.inRange(m.getDouble(MELTED), 0.0, mass, MELTED)));
        }
        return new Stored(kelvin, contents);
    }
}
