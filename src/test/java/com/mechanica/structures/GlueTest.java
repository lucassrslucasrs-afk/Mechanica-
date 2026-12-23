package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GlueMap;
import com.mechanica.structures.selection.GridBox;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.selection.Mobility;
import com.mechanica.structures.selection.SelectionMode;
import com.mechanica.structures.selection.SelectionRequest;
import com.mechanica.structures.selection.StructureLimits;
import com.mechanica.structures.selection.StructureRole;
import com.mechanica.structures.selection.StructureSelection;
import com.mechanica.structures.selection.StructureSelector;
import com.mechanica.structures.selection.StructureView;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GlueTest {
    private static final GridPos CORE = new GridPos(0, 0, 0);
    private static final StructureLimits LIMITS = new StructureLimits(1000, 1.0e6, 64);

    private static GridPos at(int x, int y, int z) {
        return new GridPos(x, y, z);
    }

    private static StructureView world(Map<GridPos, BlockTraits> blocks) {
        return new StructureView() {
            @Override
            public boolean isLoaded(GridPos pos) {
                return true;
            }

            @Override
            public BlockTraits traits(GridPos pos) {
                return blocks.getOrDefault(pos, BlockTraits.AIR);
            }
        };
    }

    private static Set<GridPos> glued(Map<GridPos, BlockTraits> blocks, GlueMap glue) {
        StructureSelection s = StructureSelector.select(world(blocks),
                SelectionRequest.of(CORE, SelectionMode.GLUED, LIMITS).withBonds(glue.within(GridBox.around(CORE, 64))));
        assertTrue(s.valid(), s.issues().toString());
        return s.blocks().keySet();
    }

    @Test
    void onlyGluedBlocksGoEvenBesideAFrame() {
        BlockTraits plain = BlockTraits.ordinary(100, 1);
        Map<GridPos, BlockTraits> blocks = new HashMap<>();
        for (int x = -2; x <= 3; x++) {
            blocks.put(at(x, 0, 0), plain);
        }
        blocks.put(at(1, 0, 0), plain.withRole(StructureRole.FRAME)); // a armacao so une sozinha nos outros modos
        blocks.put(at(1, 1, 0), plain.withSupport(Face.DOWN)); // tocha: acompanha o apoio
        blocks.put(at(0, -1, 0), plain.withMobility(Mobility.TERRAIN));
        GlueMap glue = new GlueMap();
        assertEquals(Set.of(CORE), glued(blocks, glue));
        glue.add(List.of(new Bond(CORE, Face.EAST)));
        assertEquals(Set.of(CORE, at(1, 0, 0), at(1, 1, 0)), glued(blocks, glue));
        glue.add(List.of(new Bond(at(0, -1, 0), Face.UP))); // terra vai se for colada
        assertEquals(4, glued(blocks, glue).size());
        assertEquals(2, glue.unglue(CORE));
        assertEquals(Set.of(CORE), glued(blocks, glue));
        assertEquals(0, glue.size());
    }

    /** Contra uma lista simples, com muitos chunks e coordenadas negativas. */
    @Test
    void theMapAgreesWithAPlainSet() {
        Random random = new Random(7);
        GlueMap map = new GlueMap();
        Set<Bond> plain = new HashSet<>();
        for (int i = 0; i < 20_000; i++) {
            GridPos p = at(random.nextInt(80) - 40, random.nextInt(6) - 3, random.nextInt(80) - 40);
            if (random.nextInt(4) > 0) {
                Bond b = new Bond(p, Face.values()[random.nextInt(6)]);
                assertEquals(plain.add(b) ? 1 : 0, map.add(List.of(b)));
            } else {
                int before = plain.size();
                plain.removeIf(b -> b.pos().equals(p) || b.pos().relative(b.face()).equals(p));
                assertEquals(before - plain.size(), map.unglue(p));
            }
            if (i % 500 == 0) {
                GridBox box = GridBox.between(p, at(random.nextInt(80) - 40, 3, random.nextInt(80) - 40));
                Set<Bond> inside = new HashSet<>(plain);
                inside.removeIf(b -> !box.contains(b.pos()) || !box.contains(b.pos().relative(b.face())));
                assertEquals(inside, map.within(box));
                assertEquals(plain, map.all());
                assertEquals(plain.size(), map.size());
            }
        }
    }
}
