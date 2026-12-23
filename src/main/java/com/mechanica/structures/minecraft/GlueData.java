package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GlueMap;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** A cola de um mundo (data/mechanica_glue.dat). A das estruturas montadas viaja com elas. */
public final class GlueData extends SavedData {
    private static final String NAME = "mechanica_glue";
    private static final String BONDS = "bonds";
    /** x, y, z e o lado. */
    private static final int VALUES = 4;

    private final GlueMap map = new GlueMap();
    /** Muda junto com a cola, para saber quando reenviar aos jogadores. */
    private int version;

    static GlueData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(GlueData::new, GlueData::load), NAME);
    }

    private static GlueData load(CompoundTag tag, HolderLookup.Provider registries) {
        GlueData data = new GlueData();
        int[] v = tag.getIntArray(BONDS);
        List<Bond> bonds = new ArrayList<>();
        int bad = v.length % VALUES;
        for (int i = 0; i + VALUES <= v.length; i += VALUES) {
            int face = v[i + VALUES - 1];
            if (face >= 0 && face < Face.values().length) {
                bonds.add(new Bond(new GridPos(v[i], v[i + 1], v[i + 2]), Face.values()[face]));
            } else {
                bad++;
            }
        }
        if (bad > 0) {
            Mechanica.LOGGER.error("[mechanica] {} colas ilegiveis foram ignoradas", bad);
        }
        data.map.add(bonds);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        int[] v = new int[map.size() * VALUES];
        int i = 0;
        for (Bond b : map.all()) {
            v[i++] = b.pos().x();
            v[i++] = b.pos().y();
            v[i++] = b.pos().z();
            v[i++] = b.face().ordinal();
        }
        tag.putIntArray(BONDS, v);
        return tag;
    }

    private int changed(int count) {
        if (count > 0) {
            version++;
            setDirty();
        }
        return count;
    }

    int add(Collection<Bond> bonds) {
        return changed(map.add(bonds));
    }

    int unglue(GridPos pos) {
        return changed(map.unglue(pos));
    }

    Set<Bond> within(GridBox box) {
        return map.within(box);
    }

    int version() {
        return version;
    }
}
