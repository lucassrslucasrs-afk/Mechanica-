package com.mechanica.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.config.ServerSettings;
import com.mechanica.config.StorageSettings;
import com.mechanica.storage.bulk.*;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class BulkTest {
    private static BulkStore<String> store() {
        return new BulkStore<>(String::equals);
    }

    @Test
    void holdsOneKindUntilEmpty() {
        BulkStore<String> s = store();
        assertEquals(100L, s.insert("ferro", 100, 4096));
        assertEquals(0L, s.insert("ouro", 5, 4096));
        assertEquals(3996L, s.insert("ferro", 9999, 4096));
        assertEquals(4096L, s.extract(5000));
        assertNull(s.type());
        assertEquals(5L, s.insert("ouro", 5, 4096));
    }

    @Test
    void lockKeepsTheKind() {
        BulkStore<String> s = store();
        s.setLocked(true);
        assertFalse(s.isLocked()); // nada para travar
        s.insert("ferro", 1, 10);
        s.setLocked(true);
        s.extract(1);
        assertEquals("ferro", s.type());
        assertFalse(s.accepts("ouro"));
        s.setLocked(false);
        assertTrue(s.accepts("ouro"));
    }

    @Test
    void smallerCapacityNeverDeletes() {
        BulkStore<String> s = store();
        s.insert("ferro", 4000, 4096);
        assertEquals(0L, s.insert("ferro", 10, 64));
        assertEquals(4000L, s.count());
        assertEquals(3990L, s.extract(3990));
        assertEquals(54L, s.insert("ferro", 100, 64));
        assertThrows(IllegalArgumentException.class, () -> s.extract(-1));
        assertThrows(IllegalArgumentException.class, () -> s.restore(null, 3, false));
    }

    @Test
    void packingKeepsEveryItemAndNeverNeedsMoreRoom() {
        Random r = new Random(47);
        for (int round = 0; round < 500; round++) {
            List<StackPacking.Lot<Integer>> in = new ArrayList<>();
            for (int i = r.nextInt(80); i > 0; i--) {
                int key = r.nextInt(12);
                int limit = key < 3 ? 1 : key < 6 ? 16 : 64;
                in.add(new StackPacking.Lot<>(key, 1 + r.nextInt(limit), limit));
            }
            List<StackPacking.Lot<Integer>> out = StackPacking.pack(in, Integer::equals);
            assertTrue(out.size() <= in.size());
            assertEquals(total(in), total(out));
            assertTrue(out.stream().allMatch(l -> l.count() <= l.limit()));
            assertEquals(out, StackPacking.pack(out, Integer::equals)); // ja organizado: nada muda
        }
        List<StackPacking.Lot<String>> big = List.of(new StackPacking.Lot<>("x", 99, 64), new StackPacking.Lot<>("x", 1, 64));
        assertTrue(StackPacking.pack(big, String::equals).size() <= 2);
    }

    private static Map<Integer, Integer> total(List<StackPacking.Lot<Integer>> lots) {
        return lots.stream().collect(Collectors.groupingBy(StackPacking.Lot::key, Collectors.summingInt(StackPacking.Lot::count)));
    }

    @Test
    void clusterFollowsContactAndStopsAtTheLimit() {
        Set<GridPos> blocks = Set.of(new GridPos(1, 0, 0), new GridPos(2, 0, 0), new GridPos(2, 1, 0), new GridPos(4, 0, 0));
        List<GridPos> found = BlockCluster.around(new GridPos(0, 0, 0), blocks::contains, 64);
        assertEquals(Set.of(new GridPos(1, 0, 0), new GridPos(2, 0, 0), new GridPos(2, 1, 0)), Set.copyOf(found));
        assertEquals(new GridPos(1, 0, 0), found.get(0));
        assertEquals(500, BlockCluster.around(new GridPos(0, 0, 0), p -> true, 500).size());
        assertEquals(List.of(), BlockCluster.around(new GridPos(0, 0, 0), p -> false, 10));
    }

    @Test
    void doubleChestCountsOnce() {
        GridPos a = new GridPos(1, 0, 0);
        GridPos b = new GridPos(2, 0, 0);
        GridPos alone = new GridPos(0, 1, 0);
        for (List<GridPos> order : List.of(List.of(a, b, alone), List.of(b, alone, a))) {
            List<GridPos> out = BlockCluster.withoutSecondHalves(order, p -> p.equals(a) ? b : p.equals(b) ? a : null);
            assertEquals(2, out.size());
            assertTrue(out.contains(alone));
            assertEquals(order.get(0), out.get(0));
        }
    }

    /** A mesma conta do jogo: 1 + 14 x fracao, arredondado para baixo. */
    @Test
    void comparatorFollowsTheVanillaRule() {
        assertEquals(0, ComparatorScale.signal(0));
        assertEquals(1, ComparatorScale.signal(1e-6));
        assertEquals(8, ComparatorScale.signal(0.5));
        assertEquals(14, ComparatorScale.signal(0.999));
        assertEquals(15, ComparatorScale.signal(1));
        assertEquals(15, ComparatorScale.signal(7)); // capacidade diminuida depois
        assertEquals(0, ComparatorScale.signal(Double.NaN));
    }

    @Test
    void pressureAndSettings() {
        assertEquals(101_325 + 1000 * 9.80665 * 3, LiquidColumn.bottomPressure(1000, 3), 1e-6);
        assertEquals(101_325, LiquidColumn.bottomPressure(-5, 3), 0.0);
        assertEquals(StorageSettings.defaults(), ServerSettings.defaults().storage());
        assertThrows(IllegalArgumentException.class, () -> new StorageSettings(0, 16, 64));
        assertThrows(IllegalArgumentException.class, () -> new StorageSettings(64, 9999, 64));
    }
}
