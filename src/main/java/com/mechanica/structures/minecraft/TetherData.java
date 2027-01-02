package com.mechanica.structures.minecraft;

import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.tether.Tether;
import com.mechanica.structures.tether.TetherKind;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Os cabos, barras e molas de um mundo (data/mechanica_tethers.dat). */
public final class TetherData extends SavedData implements Tethers.Store {
    private static final String NAME = "mechanica_tethers";

    final Map<UUID, Tether> tethers = new LinkedHashMap<>();
    /** Muda a cada alteracao, para saber quando reenviar aos jogadores. */
    int version;

    public static TetherData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TetherData::new, TetherData::load), NAME);
    }

    private static CompoundTag end(Tether.End e) {
        CompoundTag t = new CompoundTag();
        if (e.structure() != null) {
            t.putUUID("structure", e.structure());
        }
        t.putIntArray("pos", new int[] {e.pos().x(), e.pos().y(), e.pos().z()});
        return t;
    }

    private static Tether.End end(CompoundTag t) {
        int[] p = t.getIntArray("pos");
        if (p.length != 3) {
            return null;
        }
        return new Tether.End(t.hasUUID("structure") ? t.getUUID("structure") : null, new GridPos(p[0], p[1], p[2]));
    }

    private static TetherData load(CompoundTag tag, HolderLookup.Provider registries) {
        TetherData data = new TetherData();
        for (Tag x : tag.getList("tethers", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) x;
            try {
                Tether.End a = end(t.getCompound("a"));
                Tether.End b = end(t.getCompound("b"));
                if (a != null && b != null) {
                    Tether tether = new Tether(t.getUUID("id"), TetherKind.valueOf(t.getString("kind")), a, b, t.getDouble("length"));
                    data.tethers.put(tether.id(), tether);
                }
            } catch (IllegalArgumentException e) {
                com.mechanica.Mechanica.LOGGER.error("[mechanica] ligacao ilegivel ignorada: {}", t);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Tether t : tethers.values()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", t.id());
            c.putString("kind", t.kind().name());
            c.put("a", end(t.a()));
            c.put("b", end(t.b()));
            c.putDouble("length", t.length());
            list.add(c);
        }
        tag.put("tethers", list);
        return tag;
    }

    @Override
    public Tether get(UUID id) {
        return tethers.get(id);
    }

    @Override
    public void replace(Tether t) {
        tethers.put(t.id(), t);
        setDirty();
    }

    @Override
    public void put(Tether t) {
        tethers.put(t.id(), t);
        changed();
    }

    @Override
    public void remove(UUID id) {
        if (tethers.remove(id) != null) {
            changed();
        }
    }

    void changed() {
        version++;
        setDirty();
    }

    @Override
    public List<Tether> all() {
        return new ArrayList<>(tethers.values());
    }
}
