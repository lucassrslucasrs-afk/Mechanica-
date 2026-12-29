package com.mechanica.structures.minecraft;

import com.mechanica.Mechanica;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Projetos salvos neste mundo (data/mechanica_projects.dat). Um ilegivel e regravado intacto. */
final class ProjectData extends SavedData {
    private static final String NAME = "mechanica_projects";
    private static final int CELL = 4;

    final Map<UUID, VehicleProject> projects = new LinkedHashMap<>();
    private final List<CompoundTag> unreadable = new ArrayList<>();

    static ProjectData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ProjectData::new, ProjectData::load), NAME);
    }

    private static ProjectData load(CompoundTag tag, HolderLookup.Provider registries) {
        ProjectData out = new ProjectData();
        for (Tag t : tag.getList("projects", Tag.TAG_COMPOUND)) {
            try {
                VehicleProject p = read((CompoundTag) t, registries);
                out.projects.put(p.id(), p);
            } catch (RuntimeException e) {
                Mechanica.LOGGER.error("[mechanica] Projeto ilegivel; dados preservados sem alteracao", e);
                out.unreadable.add((CompoundTag) t.copy());
            }
        }
        return out;
    }

    static VehicleProject read(CompoundTag t, HolderLookup.Provider registries) {
        List<BlockState> palette = new ArrayList<>();
        for (Tag s : t.getList("palette", Tag.TAG_COMPOUND)) {
            palette.add(NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), (CompoundTag) s));
        }
        int[] cells = t.getIntArray("cells");
        CompoundTag fitted = t.getCompound("fitted");
        SortedMap<GridPos, BlockSnapshot> blocks = new TreeMap<>();
        for (int i = 0; i + CELL <= cells.length; i += CELL) {
            BlockState state = palette.get(cells[i + 3]);
            if (!state.isAir()) { // de um mod que saiu
                String at = "" + i / CELL;
                blocks.put(new GridPos(cells[i], cells[i + 1], cells[i + 2]), new BlockSnapshot(state, fitted.contains(at) ? fitted.getCompound(at) : null));
            }
        }
        return new VehicleProject(t.getUUID("id"), t.getString("name"), t.getUUID("owner"), t.getString("author"), blocks);
    }

    static CompoundTag write(VehicleProject p) {
        CompoundTag t = new CompoundTag();
        t.putUUID("id", p.id());
        t.putString("name", p.name());
        t.putUUID("owner", p.owner());
        t.putString("author", p.author());
        Map<BlockState, Integer> palette = new LinkedHashMap<>();
        CompoundTag fitted = new CompoundTag();
        int[] cells = new int[CELL * p.blocks().size()];
        int i = 0;
        for (Map.Entry<GridPos, BlockSnapshot> e : p.blocks().entrySet()) {
            Integer index = palette.putIfAbsent(e.getValue().state(), palette.size());
            cells[CELL * i] = e.getKey().x();
            cells[CELL * i + 1] = e.getKey().y();
            cells[CELL * i + 2] = e.getKey().z();
            cells[CELL * i + 3] = index == null ? palette.size() - 1 : index;
            if (e.getValue().data() != null) {
                fitted.put("" + i, e.getValue().data().copy());
            }
            i++;
        }
        ListTag states = new ListTag();
        palette.keySet().forEach(s -> states.add(NbtUtils.writeBlockState(s)));
        t.put("palette", states);
        t.putIntArray("cells", cells);
        t.put("fitted", fitted);
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        projects.values().forEach(p -> list.add(write(p)));
        list.addAll(unreadable);
        tag.put("projects", list);
        return tag;
    }
}
