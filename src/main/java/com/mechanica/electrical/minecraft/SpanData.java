package com.mechanica.electrical.minecraft;

import com.mechanica.electrical.grid.WireGrid;
import com.mechanica.structures.selection.GridPos;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Os cabos aereos de um mundo, com o comprimento de cada um (data/mechanica_spans.dat). */
final class SpanData extends SavedData {
    private static final String NAME = "mechanica_spans";
    final Map<WireGrid.Span, Double> spans = new LinkedHashMap<>();
    int version;

    static SpanData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(SpanData::new, SpanData::load), NAME);
    }

    private static int[] pos(GridPos p) {
        return new int[] {p.x(), p.y(), p.z()};
    }

    private static GridPos pos(int[] a) {
        return new GridPos(a[0], a[1], a[2]);
    }

    private static SpanData load(CompoundTag tag, HolderLookup.Provider registries) {
        SpanData d = new SpanData();
        for (Tag x : tag.getList("spans", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            int[] a = c.getIntArray("a");
            int[] b = c.getIntArray("b");
            if (a.length == 3 && b.length == 3 && c.getDouble("meters") > 0.0) {
                d.spans.put(new WireGrid.Span(pos(a), pos(b)), c.getDouble("meters"));
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        spans.forEach((s, m) -> {
            CompoundTag c = new CompoundTag();
            c.putIntArray("a", pos(s.a()));
            c.putIntArray("b", pos(s.b()));
            c.putDouble("meters", m);
            list.add(c);
        });
        tag.put("spans", list);
        return tag;
    }

    void changed() {
        version++;
        setDirty();
    }
}
