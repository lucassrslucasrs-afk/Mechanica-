package com.mechanica.industrial.minecraft;

import com.mechanica.industrial.panel.PartWear;
import com.mechanica.structures.minecraft.LevelStructureView;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** Pedacos de texto do painel industrial e o desgaste guardado, comuns aos controladores montados. */
public final class PanelText {
    private static final int WORN_LINES = 4;

    private PanelText() {}

    /** "4 × cilindro" para cada peca presente. */
    public static <E extends Enum<E>> List<Component> parts(Map<E, Integer> counts, Function<E, String> key) {
        List<Component> out = new ArrayList<>();
        counts.entrySet().stream().filter(e -> e.getValue() > 0).sorted(Map.Entry.comparingByKey())
                .forEach(e -> out.add(Component.translatable("panel.mechanica.part_count", e.getValue(), Component.translatable(key.apply(e.getKey())))));
        return out;
    }

    /** As pecas mais gastas, com a posicao para achar e trocar. */
    public static List<Component> worn(PartWear wear, Component part) {
        List<Component> out = new ArrayList<>();
        for (Map.Entry<GridPos, Double> e : wear.ranking(WORN_LINES)) {
            if (e.getValue() < 0.3) {
                break;
            }
            BlockPos p = LevelStructureView.toBlockPos(e.getKey());
            out.add(Component.translatable(e.getValue() >= 1.0 ? "panel.mechanica.broken_at" : "panel.mechanica.worn_at", part, p.getX(), p.getY(), p.getZ(),
                    Math.round(100.0 * e.getValue())));
        }
        return out;
    }

    public static void save(CompoundTag tag, String key, PartWear wear) {
        ListTag list = new ListTag();
        wear.snapshot().forEach((p, w) -> {
            CompoundTag t = new CompoundTag();
            t.putInt("x", p.x());
            t.putInt("y", p.y());
            t.putInt("z", p.z());
            t.putDouble("w", w);
            list.add(t);
        });
        tag.put(key, list);
    }

    public static void load(CompoundTag tag, String key, PartWear wear) {
        Map<GridPos, Double> saved = new HashMap<>();
        for (Tag t : tag.getList(key, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            saved.put(new GridPos(c.getInt("x"), c.getInt("y"), c.getInt("z")), c.getDouble("w"));
        }
        wear.restore(saved);
    }
}
