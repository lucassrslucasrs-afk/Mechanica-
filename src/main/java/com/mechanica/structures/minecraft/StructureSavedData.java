package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.api.network.Face;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.physics.body.BodyStateNbt;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.bearing.Hinge;
import com.mechanica.structures.bearing.Swing;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Registro das estruturas de um mundo (data/mechanica_structures.dat). Um registro ilegivel e regravado intacto, para nao
 * perder blocos por causa de um mod removido ou de uma versao mais nova.
 */
public final class StructureSavedData extends SavedData {
    public static final String NAME = "mechanica_structures";
    private static final String STRUCTURES = "structures";
    private static final String BLOCKS = "structure";
    private static final String BODY = "body";
    private static final String PENDING = "pending";
    private static final String EXCHANGE = "exchange";
    private static final String ORIGIN = "origin";
    private static final String TURN = "turn";
    private static final String SAVES_LEFT = "saves_left";
    private static final String SWING = "swing";
    private static final String BEARING = "bearing";
    private static final String FACING = "facing";
    private static final String ANGLE = "angle";
    private static final String SIDE = "side";

    final Map<UUID, StructureRecord<BlockSnapshot>> records = new LinkedHashMap<>();
    private final List<CompoundTag> unreadable = new ArrayList<>();

    public static SavedData.Factory<StructureSavedData> factory() {
        return new SavedData.Factory<>(StructureSavedData::new, StructureSavedData::load);
    }

    private static StructureSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        StructureSavedData data = new StructureSavedData();
        ListTag list = tag.getList(STRUCTURES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            try {
                StructureRecord<BlockSnapshot> r = read(t, registries);
                if (data.records.putIfAbsent(r.structure().id(), r) != null) {
                    throw new DataCorruptionException("Estrutura repetida: " + r.structure().id());
                }
            } catch (DataCorruptionException | RuntimeException e) {
                data.unreadable.add(t.copy());
                Mechanica.LOGGER.error("[mechanica] Estrutura ilegivel; dados preservados sem alteracao", e);
            }
        }
        return data;
    }

    private static StructureRecord<BlockSnapshot> read(CompoundTag t, HolderLookup.Provider registries) throws DataCorruptionException {
        StructureRecord.Pending pending = null;
        if (t.contains(PENDING, Tag.TAG_COMPOUND)) {
            CompoundTag p = t.getCompound(PENDING);
            int[] o = p.getIntArray(ORIGIN);
            if (o.length != 3) {
                throw new DataCorruptionException("Origem de troca pendente invalida");
            }
            pending = new StructureRecord.Pending(StructureRecord.Exchange.valueOf(p.getString(EXCHANGE)), new GridPos(o[0], o[1], o[2]),
                    QuarterTurn.valueOf(p.getString(TURN)), p.getInt(SAVES_LEFT));
        }
        return new StructureRecord<>(StructureNbt.load(t.getCompound(BLOCKS), registries.lookupOrThrow(Registries.BLOCK)),
                BodyStateNbt.load(t, BODY), pending, t.contains(SWING, Tag.TAG_COMPOUND) ? readSwing(t.getCompound(SWING)) : null);
    }

    private static Swing readSwing(CompoundTag t) throws DataCorruptionException {
        int[] p = t.getIntArray(BEARING);
        if (p.length != 3) {
            throw new DataCorruptionException("Posicao de mancal invalida");
        }
        return new Swing(new Hinge(new GridPos(p[0], p[1], p[2]), Face.valueOf(t.getString(FACING))), t.getDouble(ANGLE), t.getInt(SIDE));
    }

    private static CompoundTag writeSwing(Swing swing) {
        CompoundTag t = new CompoundTag();
        GridPos p = swing.hinge().bearing();
        t.putIntArray(BEARING, new int[] {p.x(), p.y(), p.z()});
        t.putString(FACING, swing.hinge().facing().name());
        t.putDouble(ANGLE, swing.angle());
        t.putInt(SIDE, swing.side());
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (StructureRecord<BlockSnapshot> r : records.values()) {
            CompoundTag t = new CompoundTag();
            t.put(BLOCKS, StructureNbt.save(r.structure()));
            BodyStateNbt.save(t, BODY, r.state());
            StructureRecord.Pending p = r.pending();
            if (p != null) {
                CompoundTag q = new CompoundTag();
                q.putString(EXCHANGE, p.exchange().name());
                q.putIntArray(ORIGIN, new int[] {p.origin().x(), p.origin().y(), p.origin().z()});
                q.putString(TURN, p.turn().name());
                q.putInt(SAVES_LEFT, p.savesLeft());
                t.put(PENDING, q);
            }
            if (r.swing() != null) {
                t.put(SWING, writeSwing(r.swing()));
            }
            list.add(t);
        }
        unreadable.forEach(t -> list.add(t.copy()));
        tag.put(STRUCTURES, list);
        return tag;
    }
}
