package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.structures.assembly.*;
import com.mechanica.structures.selection.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class StructureAssemblerTest {
    /** Copia imutavel de um bloco falso: tipo, lado para onde olha e itens guardados. */
    record Snap(String type, Face facing, List<String> items) {}

    private static final class Cell {
        final String type;
        final Face facing;
        List<String> items;

        Cell(Snap s) {
            type = s.type;
            facing = s.facing;
            items = new ArrayList<>(s.items);
        }

        Snap snap() {
            return new Snap(type, facing, List.copyOf(items));
        }
    }

    /** Mundo falso que pode falhar na n-esima operacao, antes, no meio ou depois de aplica-la. */
    private static final class World implements StructureWorld<Snap> {
        enum Failure { BEFORE, HALFWAY, AFTER, REFUSE }

        final Map<GridPos, Cell> cells = new HashMap<>();
        int operations;
        Set<Integer> failAt = Set.of();
        Failure failure = Failure.BEFORE;
        int settled;
        boolean settleFails;
        int height = 100;

        World put(int x, int y, int z, String type, Face facing, String... items) {
            cells.put(new GridPos(x, y, z), new Cell(new Snap(type, facing, List.of(items))));
            return this;
        }

        List<String> items() {
            List<String> all = new ArrayList<>();
            cells.values().forEach(c -> all.addAll(c.items));
            all.sort(null);
            return all;
        }

        Map<GridPos, Snap> snapshot() {
            Map<GridPos, Snap> m = new TreeMap<>();
            cells.forEach((p, c) -> m.put(p, c.snap()));
            return m;
        }

        private boolean fails() {
            return failAt.contains(operations++);
        }

        private static RuntimeException boom() {
            return new IllegalStateException("falha simulada");
        }

        @Override
        public boolean isLoaded(GridPos p) {
            return true;
        }

        @Override
        public BlockTraits traits(GridPos p) {
            Cell c = cells.get(p);
            if (c == null || c.type.equals("grama")) {
                return BlockTraits.AIR;
            }
            BlockTraits t = BlockTraits.ordinary(100, 31L * c.type.hashCode() + c.facing.ordinal());
            return switch (c.type) {
                case "chassi" -> t.withRole(StructureRole.FRAME);
                case "bau" -> t.withRole(StructureRole.STATEFUL);
                case "tocha" -> t.withSupport(c.facing);
                case "chao" -> t.withMobility(Mobility.TERRAIN);
                default -> t;
            };
        }

        @Override
        public boolean canEdit(GridPos p) {
            return p.y() < height;
        }

        @Override
        public boolean isFree(GridPos p) {
            return !cells.containsKey(p) || cells.get(p).type.equals("grama");
        }

        @Override
        public Snap capture(GridPos p) {
            return cells.containsKey(p) ? cells.get(p).snap() : new Snap("ar", Face.UP, List.of());
        }

        @Override
        public void clear(GridPos p) {
            boolean fail = fails();
            if (fail && failure == Failure.BEFORE) {
                throw boom();
            }
            if (fail && failure == Failure.REFUSE) {
                return;
            }
            if (cells.containsKey(p)) {
                cells.get(p).items.clear();
            }
            if (fail && failure == Failure.HALFWAY) {
                throw boom(); // esvaziou, mas o bloco ficou
            }
            cells.remove(p);
            if (fail) {
                throw boom();
            }
        }

        @Override
        public boolean place(GridPos p, Snap s) {
            boolean fail = fails();
            if (fail && failure == Failure.BEFORE) {
                throw boom();
            }
            if (fail && failure == Failure.REFUSE) {
                return false;
            }
            cells.put(p, new Cell(new Snap(s.type, s.facing, fail && failure == Failure.HALFWAY ? List.of() : s.items)));
            if (fail) {
                throw boom();
            }
            return true;
        }

        @Override
        public void restore(GridPos p, Snap s) {
            if (s.type.equals("ar")) {
                cells.remove(p);
            } else {
                cells.put(p, new Cell(s));
            }
        }

        @Override
        public boolean holds(GridPos p, Snap s) {
            Cell c = cells.get(p);
            return c != null && c.type.equals(s.type) && c.facing == s.facing;
        }

        @Override
        public Snap rotated(Snap s, QuarterTurn turn) {
            return new Snap(s.type, turn.rotate(s.facing), s.items);
        }

        @Override
        public void settle(List<GridPos> changed) {
            settled++;
            if (settleFails) {
                throw boom();
            }
        }
    }

    private static final GridPos SEED = new GridPos(10, 5, 10);

    private static World cart() {
        World w = new World();
        for (int x = 8; x <= 13; x++) {
            for (int z = 8; z <= 13; z++) {
                w.put(x, 4, z, "chao", Face.UP);
            }
        }
        w.put(10, 5, 10, "chassi", Face.UP).put(11, 5, 10, "chassi", Face.UP).put(12, 5, 10, "chassi", Face.UP);
        w.put(10, 6, 10, "bau", Face.NORTH, "diamante", "ferro").put(11, 6, 10, "bau", Face.EAST, "carvao");
        w.put(12, 6, 10, "tabua", Face.UP).put(12, 7, 10, "tocha", Face.DOWN);
        return w;
    }

    private static SelectionRequest request(Set<Bond> bonds) {
        return new SelectionRequest(SEED, SelectionMode.FRAME, Set.of(), bonds, null, new StructureLimits(500, 1e6, 64), Set.of());
    }

    private static AssemblyResult<Snap> assemble(World w) {
        SelectionRequest r = request(Set.of());
        return StructureAssembler.assemble(w, r, StructureSelector.select(w, r));
    }

    private static List<String> items(World w, AssembledStructure<Snap> s) {
        List<String> all = w.items();
        if (s != null && !s.released()) {
            s.parts().values().forEach(p -> all.addAll(p.block().items()));
        }
        all.sort(null);
        return all;
    }

    private static int blocks(World w, AssembledStructure<Snap> s) {
        return w.cells.size() + (s == null || s.released() ? 0 : s.parts().size());
    }

    @Test
    void roundTripLeavesTheWorldIdentical() {
        World w = cart();
        Map<GridPos, Snap> before = w.snapshot();
        AssemblyResult<Snap> a = assemble(w);
        assertEquals(AssemblyResult.Status.ASSEMBLED, a.status());
        assertNull(a.failure());
        assertEquals(7, a.structure().parts().size());
        assertEquals(700, a.structure().massKg(), 1e-9);
        assertEquals(36, w.cells.size()); // so o chao
        assertTrue(w.items().isEmpty());
        assertEquals(new GridBox(new GridPos(0, 0, 0), new GridPos(2, 2, 0)), a.structure().bounds());
        DisassemblyResult d = StructureAssembler.disassemble(w, a.structure(), SEED, QuarterTurn.NONE);
        assertEquals(DisassemblyResult.Status.PLACED, d.status());
        assertEquals(before, w.snapshot());
        assertTrue(a.structure().released());
        assertEquals(2, w.settled); // vizinhos avisados uma vez em cada operacao
    }

    @Test
    void aStructureCannotBePlacedTwice() {
        World w = cart();
        AssembledStructure<Snap> s = assemble(w).structure();
        StructureAssembler.disassemble(w, s, SEED, QuarterTurn.NONE);
        assertThrows(IllegalStateException.class, () -> StructureAssembler.disassemble(w, s, new GridPos(50, 50, 50), QuarterTurn.NONE));
        assertThrows(IllegalStateException.class, () -> s.update(new GridPos(0, 0, 0), new Snap("x", Face.UP, List.of())));
        assertEquals(List.of("carvao", "diamante", "ferro"), w.items());
    }

    @Test
    void rotationMovesPositionsFacingsSupportAndGlue() {
        World w = cart();
        w.put(9, 6, 10, "tocha", Face.EAST); // presa na lateral do bau, a oeste dele
        Set<Bond> bonds = Set.of(new Bond(new GridPos(10, 6, 10), Face.EAST), new Bond(new GridPos(0, 0, 0), Face.EAST));
        SelectionRequest r = request(bonds);
        AssembledStructure<Snap> s = StructureAssembler.assemble(w, r, StructureSelector.select(w, r)).structure();
        assertEquals(8, s.parts().size());
        assertEquals(1, s.bonds().size()); // a cola de fora foi descartada
        GridPos o = new GridPos(30, 5, 30);
        DisassemblyResult d = StructureAssembler.disassemble(w, s, o, QuarterTurn.CLOCKWISE);
        assertEquals(DisassemblyResult.Status.PLACED, d.status());
        assertEquals(Face.EAST, w.cells.get(new GridPos(30, 6, 30)).facing); // olhava ao norte
        assertEquals(Face.SOUTH, w.cells.get(new GridPos(30, 6, 31)).facing); // leste -> sul, e a posicao tambem
        assertEquals(Face.SOUTH, w.cells.get(new GridPos(30, 6, 29)).facing); // tocha continua apontando para o bau
        assertEquals(Set.of(new Bond(new GridPos(30, 6, 30), Face.SOUTH)), d.bonds());
        // a estrutura colocada e reconhecida de novo, igual
        SelectionRequest again = new SelectionRequest(o, SelectionMode.FRAME, Set.of(), d.bonds(), null, new StructureLimits(500, 1e6, 64), Set.of());
        assertEquals(8, StructureSelector.select(w, again).blocks().size());
    }

    @Test
    void fourTurnsAreTheIdentityAndAgreeOnFaces() {
        GridPos p = new GridPos(3, 4, -7);
        GridPos q = p;
        for (int i = 0; i < 4; i++) {
            q = QuarterTurn.CLOCKWISE.rotate(q);
        }
        assertEquals(p, q);
        for (QuarterTurn t : QuarterTurn.values()) {
            for (Face f : Face.values()) {
                assertEquals(t.rotate(p.relative(f)), t.rotate(p).relative(t.rotate(f))); // vizinho girado = vizinho na face girada
            }
        }
        assertEquals(p, QuarterTurn.COUNTERCLOCKWISE.rotate(QuarterTurn.CLOCKWISE.rotate(p)));
        assertEquals(QuarterTurn.HALF.rotate(p), QuarterTurn.CLOCKWISE.rotate(QuarterTurn.CLOCKWISE.rotate(p)));
    }

    @Test
    void obstaclesBlockWithoutChangingAnything() {
        World w = cart();
        AssembledStructure<Snap> s = assemble(w).structure();
        w.put(31, 6, 30, "pedra", Face.UP).put(30, 5, 30, "grama", Face.UP);
        Map<GridPos, Snap> before = w.snapshot();
        DisassemblyResult d = StructureAssembler.disassemble(w, s, new GridPos(30, 5, 30), QuarterTurn.NONE);
        assertEquals(DisassemblyResult.Status.BLOCKED, d.status());
        assertEquals(List.of(new GridPos(31, 6, 30)), d.positions());
        assertEquals(before, w.snapshot());
        assertFalse(s.released());
        w.height = 6;
        assertEquals(DisassemblyResult.Status.BLOCKED, StructureAssembler.disassemble(w, s, SEED, QuarterTurn.NONE).status()); // fora do mundo
        w.height = 100;
        w.cells.remove(new GridPos(31, 6, 30));
        assertEquals(DisassemblyResult.Status.PLACED,
                StructureAssembler.disassemble(w, s, new GridPos(30, 5, 30), QuarterTurn.NONE).status()); // grama e substituida
        assertEquals("chassi", w.cells.get(new GridPos(30, 5, 30)).type);
    }

    @Test
    void staleOrInvalidPreviewsAreRefused() {
        World w = cart();
        SelectionRequest r = request(Set.of());
        StructureSelection preview = StructureSelector.select(w, r);
        w.put(11, 6, 10, "tabua", Face.UP);
        Map<GridPos, Snap> before = w.snapshot();
        AssemblyResult<Snap> a = StructureAssembler.assemble(w, r, preview);
        assertEquals(AssemblyResult.Status.CHANGED, a.status());
        assertNull(a.structure());
        assertEquals(before, w.snapshot());
        w.cells.remove(SEED);
        assertEquals(AssemblyResult.Status.INVALID, StructureAssembler.assemble(w, r, preview).status());
    }

    @Test
    void contentsChangedWhileMovingComeBack() {
        World w = cart();
        AssembledStructure<Snap> s = assemble(w).structure();
        s.update(new GridPos(0, 1, 0), new Snap("bau", Face.NORTH, List.of("esmeralda")));
        assertThrows(IllegalArgumentException.class, () -> s.update(new GridPos(9, 9, 9), new Snap("bau", Face.NORTH, List.of())));
        StructureAssembler.disassemble(w, s, SEED, QuarterTurn.NONE);
        assertEquals(List.of("carvao", "esmeralda"), w.items());
    }

    /** Uma falha em cada operacao possivel, de cada tipo: o mundo volta exatamente como era. */
    @Test
    void anySingleFailureWhileAssemblingIsUndone() {
        Map<GridPos, Snap> before = cart().snapshot();
        for (World.Failure f : World.Failure.values()) {
            for (int n = 0; n < 7; n++) {
                World w = cart();
                w.failure = f;
                w.failAt = Set.of(n);
                AssemblyResult<Snap> a = assemble(w);
                assertEquals(AssemblyResult.Status.ROLLED_BACK, a.status(), f + " " + n);
                assertNotNull(a.failure());
                assertNull(a.structure());
                assertEquals(before, w.snapshot(), f + " " + n);
            }
        }
    }

    @Test
    void anySingleFailureWhileDisassemblingIsUndone() {
        for (World.Failure f : World.Failure.values()) {
            for (int n = 0; n < 7; n++) {
                World w = cart();
                AssembledStructure<Snap> s = assemble(w).structure();
                w.put(30, 5, 30, "grama", Face.UP);
                Map<GridPos, Snap> before = w.snapshot();
                w.failure = f;
                w.operations = 0;
                w.failAt = Set.of(n);
                DisassemblyResult d = StructureAssembler.disassemble(w, s, new GridPos(30, 5, 30), QuarterTurn.HALF);
                assertEquals(DisassemblyResult.Status.ROLLED_BACK, d.status(), f + " " + n);
                assertEquals(before, w.snapshot(), f + " " + n);
                assertEquals(7, s.parts().size());
                w.failAt = Set.of();
                assertEquals(DisassemblyResult.Status.PLACED, StructureAssembler.disassemble(w, s, SEED, QuarterTurn.NONE).status());
                assertEquals(cart().items(), w.items());
            }
        }
    }

    /** Falhas multiplas, inclusive durante o desfazer: nada some e nada duplica, mesmo que fique dividido. */
    @Test
    void repeatedFailuresNeverLoseOrDuplicateAnything() {
        Random r = new Random(27);
        int partial = 0;
        for (int trial = 0; trial < 20_000; trial++) {
            World w = cart();
            List<String> items = w.items();
            int blocks = w.cells.size();
            w.failure = World.Failure.values()[r.nextInt(4)];
            Set<Integer> fail = new java.util.HashSet<>();
            int count = 1 + r.nextInt(w.failure == World.Failure.HALFWAY ? 2 : 6);
            for (int i = 0; i < count; i++) {
                fail.add(r.nextInt(14));
            }
            w.failAt = fail;
            AssemblyResult<Snap> a = assemble(w);
            AssembledStructure<Snap> s = a.structure();
            assertEquals(items, items(w, s), "montagem " + trial + " " + w.failure + fail);
            assertEquals(blocks, blocks(w, s));
            if (a.status() == AssemblyResult.Status.PARTIAL) {
                partial++;
            }
            if (s == null) {
                continue;
            }
            w.operations = 0;
            DisassemblyResult d = StructureAssembler.disassemble(w, s, SEED, QuarterTurn.NONE);
            assertEquals(items, items(w, s), "volta " + trial + " " + w.failure + fail);
            assertEquals(blocks, blocks(w, s));
            if (d.status() == DisassemblyResult.Status.PARTIAL) {
                partial++;
                assertFalse(d.positions().isEmpty());
            }
        }
        assertTrue(partial > 50, "casos parciais exercitados: " + partial);
    }

    @Test
    void errorsWhileNotifyingNeighborsDoNotDuplicate() {
        World w = cart();
        w.settleFails = true;
        AssemblyResult<Snap> a = assemble(w);
        assertEquals(AssemblyResult.Status.ASSEMBLED, a.status());
        assertNotNull(a.failure());
        DisassemblyResult d = StructureAssembler.disassemble(w, a.structure(), SEED, QuarterTurn.NONE);
        assertEquals(DisassemblyResult.Status.PLACED, d.status());
        assertNotNull(d.failure());
        assertTrue(a.structure().released());
        assertEquals(cart().snapshot(), w.snapshot());
    }
}
