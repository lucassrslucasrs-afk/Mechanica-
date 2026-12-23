package com.mechanica.structures.minecraft;

import com.mechanica.registry.Ids;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Tags de bloco (data/mechanica/tags/block/structure/) que classificam blocos sem mexer no codigo. */
public final class StructureTags {
    public static final TagKey<Block> FRAME = tag("frame");
    public static final TagKey<Block> TERRAIN = tag("terrain");
    public static final TagKey<Block> IMMOVABLE = tag("immovable");
    public static final TagKey<Block> JOINT = tag("joint");
    public static final TagKey<Block> CONTROLLER = tag("controller");
    public static final TagKey<Block> SEAT = tag("seat");

    private StructureTags() {}

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, Ids.id("structure/" + name));
    }
}
