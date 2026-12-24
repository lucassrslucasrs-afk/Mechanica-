package com.mechanica.progression;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.testing.Json;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Confere a arvore de tecnologias contra as receitas de verdade. */
class ProgressionTest {
    /**
     * @param requires tecnologias anteriores
     * @param evidence itens que provam que ela foi dominada
     * @param recipes receitas que aparecem quando as anteriores estao prontas
     */
    private record Technology(Set<String> requires, Set<String> evidence, List<String> recipes, String parent) {}

    private static String own(Object id) {
        assertTrue(id.toString().startsWith("mechanica:"), id.toString());
        return id.toString().substring("mechanica:".length());
    }

    private static Set<String> required(Map<String, Object> criterion) {
        Set<String> out = new TreeSet<>();
        for (Object condition : Json.list(Json.object(criterion.get("conditions")).get("player"))) {
            Map<String, Object> specific = Json.object(Json.object(Json.object(condition).get("predicate")).get("type_specific"));
            Json.object(specific.get("advancements")).forEach((id, done) -> {
                assertEquals(Boolean.TRUE, done);
                out.add(own(id));
            });
        }
        return out;
    }

    private static Map<String, Technology> tree() throws IOException {
        Map<String, Map<String, Object>> files = Crafting.read(Crafting.DATA.resolve("advancement"));
        files.keySet().removeIf(k -> k.startsWith("gift/")); // presente, e nao tecnologia
        Map<String, Technology> out = new TreeMap<>();
        for (Map.Entry<String, Map<String, Object>> e : files.entrySet()) {
            if (e.getKey().startsWith("unlock/")) {
                continue;
            }
            Map<String, Object> unlock = files.get("unlock/" + e.getKey());
            assertNotNull(unlock, e.getKey());
            Set<String> requires = required(Json.object(Json.object(unlock.get("criteria")).get("ready")));
            Set<String> evidence = new TreeSet<>();
            Json.object(e.getValue().get("criteria")).forEach((name, c) -> {
                assertEquals(requires, required(Json.object(c)), e.getKey() + ": as duas metades pedem coisas diferentes");
                Json.list(Json.object(Json.object(c).get("conditions")).get("items")).forEach(i -> evidence.add(Json.object(i).get("items").toString()));
            });
            List<String> recipes = Json.list(Json.object(unlock.get("rewards")).get("recipes")).stream().map(ProgressionTest::own).toList();
            Object parent = e.getValue().get("parent");
            out.put(e.getKey(), new Technology(requires, evidence, recipes, parent == null ? null : own(parent)));
        }
        assertEquals(2 * out.size(), files.size());
        return out;
    }

    /** Todas as anteriores, diretas ou nao. */
    private static Set<String> ancestors(Map<String, Technology> tree, String id) {
        Set<String> out = new TreeSet<>();
        List<String> open = new ArrayList<>(List.of(id));
        while (!open.isEmpty()) {
            for (String r : tree.get(open.remove(0)).requires()) {
                assertTrue(tree.containsKey(r), r);
                if (out.add(r)) {
                    open.add(r);
                }
            }
        }
        return out;
    }

    @Test
    void treeHasOneRootAndNoCycles() throws IOException {
        Map<String, Technology> tree = tree();
        int roots = 0;
        for (Map.Entry<String, Technology> e : tree.entrySet()) {
            Technology t = e.getValue();
            assertFalse(ancestors(tree, e.getKey()).contains(e.getKey()), "ciclo em " + e.getKey());
            assertFalse(t.evidence().isEmpty());
            if (t.requires().isEmpty()) {
                roots++;
                assertNull(t.parent());
            } else {
                assertTrue(t.requires().contains(t.parent()), e.getKey());
                for (String r : t.requires()) { // nada pedido duas vezes: por outra e diretamente
                    Set<String> others = new HashSet<>(t.requires());
                    others.remove(r);
                    others.forEach(o -> assertFalse(ancestors(tree, o).contains(r), e.getKey() + ": " + r + " ja vem com " + o));
                }
            }
        }
        assertEquals(1, roots);
    }

    @Test
    void everyRecipeBelongsToOneTechnologyAndEverythingCanBeReached() throws IOException {
        Crafting crafting = new Crafting();
        Set<String> seen = new TreeSet<>();
        for (Technology t : tree().values()) {
            t.recipes().forEach(r -> assertTrue(seen.add(r), r + " em duas tecnologias"));
        }
        assertEquals(crafting.recipes.keySet(), seen);
        Set<String> have = crafting.reachable(Set.of());
        crafting.ways.forEach(w -> assertTrue(have.contains(w.output()), w.output() + " e impossivel de obter"));
    }

    /**
     * O nucleo da progressao: cada receita depende MESMO de cada tecnologia anterior. Sem algum item que prova a anterior, a
     * receita e impossivel, ainda que o jogador a conheca.
     */
    @Test
    void everyDependencyIsPhysical() throws IOException {
        Crafting crafting = new Crafting();
        Map<String, Technology> tree = tree();
        List<String> loose = new ArrayList<>();
        for (Map.Entry<String, Technology> e : tree.entrySet()) {
            for (String before : e.getValue().requires()) {
                for (String recipe : e.getValue().recipes()) {
                    boolean needed = tree.get(before).evidence().stream()
                            .anyMatch(item -> !crafting.canMake(crafting.recipes.get(recipe), crafting.reachable(Set.of(item))));
                    if (!needed) {
                        loose.add(e.getKey() + "/" + recipe + " nao precisa de " + before);
                    }
                }
            }
        }
        assertEquals(List.of(), loose);
    }

    /** Nenhuma tecnologia se completa sem TODAS as anteriores, diretas ou nao. */
    @Test
    void noTechnologyCanBeSkipped() throws IOException {
        Crafting crafting = new Crafting();
        Map<String, Technology> tree = tree();
        List<String> early = new ArrayList<>();
        for (String id : tree.keySet()) {
            for (String before : ancestors(tree, id)) {
                boolean blocked = tree.get(before).evidence().stream()
                        .anyMatch(item -> !crafting.reachable(Set.of(item)).containsAll(tree.get(id).evidence()));
                if (!blocked) {
                    early.add(id + " sem " + before);
                }
            }
        }
        assertEquals(List.of(), early);
        assertEquals(8, ancestors(tree, "high_performance").size());
    }

    /** O contrario: nenhuma tecnologia esconde uma exigencia que a arvore nao mostra. */
    @Test
    void noHiddenDependency() throws IOException {
        Crafting crafting = new Crafting();
        Map<String, Technology> tree = tree();
        List<String> hidden = new ArrayList<>();
        for (String id : tree.keySet()) {
            Set<String> shown = ancestors(tree, id);
            for (String other : tree.keySet()) {
                if (other.equals(id) || shown.contains(other)) {
                    continue;
                }
                for (String item : tree.get(other).evidence()) {
                    Set<String> have = crafting.reachable(Set.of(item));
                    if (!have.containsAll(tree.get(id).evidence())) {
                        hidden.add(id + " precisa de " + item + ", de " + other);
                    }
                    for (String recipe : tree.get(id).recipes()) {
                        if (!crafting.canMake(crafting.recipes.get(recipe), have)) {
                            hidden.add(id + "/" + recipe + " precisa de " + item + ", de " + other);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), hidden);
    }

    /** Cada coisa no lugar certo: o que leva peca montada e montado na montadora, nao na bancada. */
    @Test
    void benchNeverUsesAssembledParts() throws IOException {
        Crafting crafting = new Crafting();
        Set<String> assembled = crafting.reachable(Set.of());
        assembled.removeAll(crafting.reachable(Set.of("mechanica:assembler")));
        assembled.remove("mechanica:assembler");
        assertTrue(assembled.contains("mechanica:machine_frame"));
        crafting.recipes.forEach((name, way) -> {
            assertFalse(assembled.contains(way.output()), name);
            way.inputs().forEach(i -> assertFalse(assembled.contains(i), name + " usa " + i));
        });
        Set<String> machines = new TreeSet<>();
        for (Crafting.Way w : crafting.ways) {
            w.inputs().stream().filter(Set.of("mechanica:press", "mechanica:casting_table", "mechanica:heat_treater", "mechanica:saw", "mechanica:lathe",
                    "mechanica:drill", "mechanica:mill", "mechanica:assembler", "mechanica:grinder", "mechanica:compactor")::contains).forEach(machines::add);
        }
        assertEquals(10, machines.size());
    }
}
