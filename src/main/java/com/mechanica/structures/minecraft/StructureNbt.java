package com.mechanica.structures.minecraft;

import com.mechanica.api.network.Face;
import com.mechanica.data.DataCorruptionException;
import com.mechanica.data.NbtKeys;
import com.mechanica.data.VersionCheck;
import com.mechanica.data.migration.MigrationChain;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.Mobility;
import com.mechanica.structures.selection.StructureRole;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Persistencia de uma estrutura montada. Se a leitura falhar, quem chama deve guardar o NBT original intacto: um bloco
 * desconhecido (mod removido) recusa a leitura inteira em vez de sumir em silencio.
 */
public final class StructureNbt {
    private static final MigrationChain<CompoundTag> MIGRATIONS = MigrationChain.<CompoundTag>builder(1).build();
    private static final String ID = "id";
    private static final String BLOCKS = "blocks";
    private static final String BONDS = "bonds";
    private static final String POS = "pos";
    private static final String STATE = "state";
    private static final String DATA = "data";
    private static final String MASS = "mass_kg";
    private static final String MOBILITY = "mobility";
    private static final String ROLE = "role";
    private static final String SUPPORT = "support";
    private static final String PARTNER = "partner";
    private static final String FACE = "face";
    private static final String BLOCK_NAME = "Name";

    private StructureNbt() {}

    public static CompoundTag save(AssembledStructure<BlockSnapshot> structure) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(NbtKeys.DATA_VERSION, MIGRATIONS.currentVersion());
        tag.putUUID(ID, structure.id());
        ListTag blocks = new ListTag();
        structure.parts().forEach((pos, part) -> {
            CompoundTag b = new CompoundTag();
            putPos(b, pos);
            b.put(STATE, NbtUtils.writeBlockState(part.block().state()));
            if (part.block().data() != null) {
                b.put(DATA, part.block().data().copy());
            }
            BlockTraits t = part.traits();
            b.putDouble(MASS, t.massKg());
            b.putString(MOBILITY, t.mobility().name());
            b.putString(ROLE, t.role().name());
            if (t.support() != null) {
                b.putString(SUPPORT, t.support().name());
            }
            if (t.partner() != null) {
                b.putString(PARTNER, t.partner().name());
            }
            blocks.add(b);
        });
        tag.put(BLOCKS, blocks);
        ListTag bonds = new ListTag();
        for (Bond bond : structure.bonds()) {
            CompoundTag b = new CompoundTag();
            putPos(b, bond.pos());
            b.putString(FACE, bond.face().name());
            bonds.add(b);
        }
        tag.put(BONDS, bonds);
        return tag;
    }

    public static AssembledStructure<BlockSnapshot> load(CompoundTag stored, HolderGetter<Block> registry)
            throws DataCorruptionException {
        int version = stored.getInt(NbtKeys.DATA_VERSION);
        VersionCheck.Status status = VersionCheck.classify(version, MIGRATIONS.currentVersion());
        if (status == VersionCheck.Status.NEWER || status == VersionCheck.Status.INVALID) {
            throw new DataCorruptionException("Versao de estrutura nao suportada: " + version);
        }
        CompoundTag tag = MIGRATIONS.migrate(stored.copy(), version);
        try {
            TreeMap<GridPos, AssembledStructure.Part<BlockSnapshot>> parts = new TreeMap<>();
            ListTag blocks = tag.getList(BLOCKS, Tag.TAG_COMPOUND);
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompound(i);
                BlockState state = NbtUtils.readBlockState(registry, b.getCompound(STATE));
                if (state.isAir()) {
                    throw new DataCorruptionException("Bloco desconhecido: " + b.getCompound(STATE).getString(BLOCK_NAME));
                }
                BlockTraits traits = new BlockTraits(Mobility.valueOf(b.getString(MOBILITY)), StructureRole.valueOf(b.getString(ROLE)),
                        b.getDouble(MASS), face(b, SUPPORT), face(b, PARTNER), false, Block.getId(state));
                CompoundTag data = b.contains(DATA, Tag.TAG_COMPOUND) ? b.getCompound(DATA).copy() : null;
                if (parts.put(pos(b), new AssembledStructure.Part<>(traits, new BlockSnapshot(state, data))) != null) {
                    throw new DataCorruptionException("Posicao repetida na estrutura: " + pos(b));
                }
            }
            Set<Bond> bonds = new HashSet<>();
            ListTag list = tag.getList(BONDS, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                bonds.add(new Bond(pos(list.getCompound(i)), face(list.getCompound(i), FACE)));
            }
            return new AssembledStructure<>(tag.getUUID(ID), parts, bonds);
        } catch (RuntimeException e) {
            throw new DataCorruptionException("Estrutura ilegivel", e);
        }
    }

    private static void putPos(CompoundTag tag, GridPos p) {
        tag.putIntArray(POS, new int[] {p.x(), p.y(), p.z()});
    }

    private static GridPos pos(CompoundTag tag) {
        int[] p = tag.getIntArray(POS);
        if (p.length != 3) {
            throw new IllegalArgumentException("Posicao invalida");
        }
        return new GridPos(p[0], p[1], p[2]);
    }

    private static Face face(CompoundTag tag, String key) {
        return tag.contains(key, Tag.TAG_STRING) ? Face.valueOf(tag.getString(key)) : null;
    }
}
