package com.mechanica.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.storage.supply.*;
import com.mechanica.storage.transport.*;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class SupplyTest {
    private static Need<String, String> need(String post, int priority, int desired, long present, long moving, int distance) {
        return new Need<>(post, "carvao", priority, desired, present, moving, distance);
    }

    private static List<String> order(List<Need<String, String>> needs) {
        return SupplyPlanner.order(needs).stream().map(Need::post).toList();
    }

    @Test
    void priorityThenEmptiestThenNearest() {
        assertEquals(List.of("urgente", "vazio", "perto", "longe"), order(List.of(need("longe", 2, 64, 32, 0, 50), need("cheio", 1, 64, 64, 0, 1),
                need("perto", 2, 64, 16, 16, 5), need("vazio", 2, 64, 0, 0, 90), need("urgente", 1, 64, 60, 0, 99), need("vindo", 1, 8, 0, 8, 1))));
    }

    @Test
    void amountRespectsReserveAndBatch() {
        Need<String, String> n = need("a", 1, 64, 10, 4, 1);
        assertEquals(50L, n.missing());
        assertEquals(4, SupplyPlanner.amount(n, 1000, 0, 4));
        assertEquals(3, SupplyPlanner.amount(n, 67, 64, 4));
        assertEquals(0, SupplyPlanner.amount(n, 64, 64, 4));
        assertEquals(0, SupplyPlanner.amount(n, 5, 64, 4));
        assertEquals(0, SupplyPlanner.amount(need("a", 1, 64, 100, 0, 1), 1000, 0, 4)); // tem de sobra
        assertThrows(IllegalArgumentException.class, () -> need("a", 1, 0, 0, 0, 1));
    }

    private static Function<GridPos, List<GridPos>> graph(Map<GridPos, List<GridPos>> edges) {
        return p -> edges.getOrDefault(p, List.of());
    }

    private static GridPos at(int x, int z) {
        return new GridPos(x, 0, z);
    }

    @Test
    void routesFollowTheDirectionAndSurviveLoops() {
        Map<GridPos, List<GridPos>> edges = Map.of(at(0, 0), List.of(at(1, 0)), at(1, 0), List.of(at(2, 0), at(1, 1)), at(1, 1), List.of(at(0, 1)),
                at(0, 1), List.of(at(0, 0)), at(9, 9), List.of(at(0, 0)));
        Map<GridPos, Integer> d = RouteSearch.distances(at(0, 0), graph(edges));
        assertEquals(Map.of(at(0, 0), 0, at(1, 0), 1, at(2, 0), 2, at(1, 1), 2, at(0, 1), 3), d); // ninguem volta para (9, 9)
        assertEquals(RouteSearch.MAX_BLOCKS, RouteSearch.distances(at(0, 0), p -> List.of(p.relative(Face.EAST), p.relative(Face.SOUTH))).size());
    }

    @Test
    void forkPicksTheShortestWay() {
        Map<GridPos, List<GridPos>> edges = Map.of(at(1, 0), List.of(at(2, 0)), at(2, 0), List.of(at(3, 0)), at(0, 1), List.of(at(3, 0), at(5, 5)));
        Map<GridPos, String> best = RouteSearch.bestExits(Map.of("frente", at(1, 0), "lado", at(0, 1)), graph(edges));
        assertEquals("lado", best.get(at(3, 0)));
        assertEquals("lado", best.get(at(5, 5)));
        assertEquals("frente", best.get(at(2, 0)));
        assertNull(best.get(at(7, 7)));
    }

    /**
     * Uma linha com dois postos que consomem: o estoque chega ao pedido, nunca passa dele, os dois recebem por igual
     * quando falta material, e a origem guarda a reserva.
     */
    @Test
    void lineKeepsStockWithoutOversupply() {
        record Cargo(int count, int post) {}
        List<Belt<Cargo>> trunk = List.of(new Belt<>(), new Belt<>(), new Belt<>());
        List<Belt<Cargo>> branch = List.of(new Belt<>(), new Belt<>());
        long[] stock = {0, 0};
        long source = 3000;
        int desired = 40;
        long used = 0;
        for (int t = 0; t < 20_000; t++) {
            long tick = t;
            Map<Integer, Long> moving = new HashMap<>();
            for (List<Belt<Cargo>> part : List.of(trunk, branch)) {
                part.forEach(b -> b.parcels().forEach(p -> moving.merge(p.item().post(), (long) p.item().count(), Long::sum)));
            }
            if (t % 7 == 0) {
                List<Need<Integer, String>> needs = new ArrayList<>();
                for (int p = 0; p < 2; p++) {
                    assertTrue(stock[p] + moving.getOrDefault(p, 0L) <= desired);
                    needs.add(new Need<>(p, "x", 2, desired, stock[p], moving.getOrDefault(p, 0L), 3 + p));
                }
                for (Need<Integer, String> n : SupplyPlanner.order(needs)) {
                    int amount = SupplyPlanner.amount(n, source, 100, 4);
                    if (amount > 0 && trunk.get(0).enter(new Cargo(amount, n.post()), 0, 0, t)) {
                        source -= amount;
                        break;
                    }
                }
            }
            for (int i = 0; i < 2; i++) {
                int k = i;
                trunk.get(i).advance(0.08, t, (c, over) -> trunk.get(k + 1).enter(c, 0, over, tick) ? null : c);
            }
            trunk.get(2).advance(0.08, t, (c, over) -> branch.get(c.post()).enter(c, 0, over, tick) ? null : c); // desvio pela rota
            for (int p = 0; p < 2; p++) {
                int post = p;
                branch.get(p).advance(0.08, t, (c, over) -> {
                    assertEquals(post, c.post());
                    stock[post] += c.count();
                    return null;
                });
                if (t % 10 == 5 * p && stock[p] > 0) {
                    stock[p]--;
                    used++;
                }
            }
            if (t == 1000) {
                assertTrue(stock[0] >= desired - 8 && stock[1] >= desired - 8, stock[0] + ", " + stock[1]);
            }
        }
        assertEquals(100, source); // acabou, menos a reserva
        long left = stock[0] + stock[1];
        for (List<Belt<Cargo>> part : List.of(trunk, branch)) {
            left += part.stream().flatMap(b -> b.parcels().stream()).mapToInt(p -> p.item().count()).sum();
        }
        assertEquals(2900, used + left);
    }
}
