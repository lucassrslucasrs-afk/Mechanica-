package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.physics.body.BodyState;
import com.mechanica.structures.assembly.*;
import com.mechanica.structures.recovery.StructureRecord;
import com.mechanica.structures.recovery.StructureRecovery;
import com.mechanica.structures.selection.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

/** Quedas do jogo entre o salvamento dos chunks e o do registro. */
class StructureRecoveryTest {
    /** Cada bloco e um texto unico: da para contar exatamente onde cada um esta. */
    private static final class World implements StructureWorld<String> {
        final Map<GridPos, String> cells = new HashMap<>();

        @Override
        public boolean isLoaded(GridPos p) {
            return true;
        }

        @Override
        public BlockTraits traits(GridPos p) {
            String s = cells.get(p);
            return s == null ? BlockTraits.AIR : BlockTraits.ordinary(100, s.hashCode()).withRole(StructureRole.FRAME);
        }

        @Override
        public boolean canEdit(GridPos p) {
            return true;
        }

        @Override
        public boolean isFree(GridPos p) {
            return !cells.containsKey(p);
        }

        @Override
        public String capture(GridPos p) {
            return cells.getOrDefault(p, "ar");
        }

        @Override
        public void clear(GridPos p) {
            cells.remove(p);
        }

        @Override
        public boolean place(GridPos p, String b) {
            cells.put(p, b);
            return true;
        }

        @Override
        public void restore(GridPos p, String b) {
            cells.remove(p);
        }

        @Override
        public boolean holds(GridPos p, String b) {
            return b.equals(cells.get(p));
        }

        @Override
        public String rotated(String b, QuarterTurn t) {
            return b;
        }

        @Override
        public void settle(List<GridPos> changed) {}
    }

    private static final GridPos SEED = new GridPos(0, 0, 0);

    private static World world() {
        World w = new World();
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                w.cells.put(new GridPos(x, 0, z), "b" + x + "_" + z);
            }
        }
        return w;
    }

    private static AssembledStructure<String> assemble(World w) {
        SelectionRequest r = SelectionRequest.of(SEED, SelectionMode.FRAME, new StructureLimits(100, 1e6, 32));
        return StructureAssembler.assemble(w, r, StructureSelector.select(w, r)).structure();
    }

    private static StructureRecord<String> record(AssembledStructure<String> s, StructureRecord.Exchange e, GridPos o, QuarterTurn t) {
        return new StructureRecord<>(s, BodyState.atRest(new Vector3d()), new StructureRecord.Pending(e, o, t, StructureRecord.SAVES_TO_CONFIRM));
    }

    /** Mundo depois da queda: cada "chunk" (faixa de x) ficou na versao antiga ou na nova. */
    private static World crash(Map<GridPos, String> old, Map<GridPos, String> now, Random r) {
        Map<Integer, Boolean> saved = new HashMap<>();
        World w = new World();
        old.forEach((p, b) -> {
            if (!saved.computeIfAbsent(p.x() >> 1, k -> r.nextBoolean())) {
                w.cells.put(p, b);
            }
        });
        now.forEach((p, b) -> {
            if (saved.computeIfAbsent(p.x() >> 1, k -> r.nextBoolean())) {
                w.cells.put(p, b);
            }
        });
        return w;
    }

    private static void assertEveryBlockExistsOnce(World w, Optional<StructureRecord<String>> r) {
        Map<String, Integer> count = new HashMap<>();
        w.cells.values().forEach(b -> count.merge(b, 1, Integer::sum));
        r.ifPresent(x -> x.structure().parts().values().forEach(p -> count.merge(p.block(), 1, Integer::sum)));
        assertEquals(36, count.size());
        assertTrue(count.values().stream().allMatch(n -> n == 1), count.toString());
    }

    @Test
    void crashAfterAssemblyKeepsEachBlockOnce() {
        Random r = new Random(1);
        for (int i = 0; i < 200; i++) {
            World w = world();
            Map<GridPos, String> old = new HashMap<>(w.cells);
            StructureRecord<String> rec = record(assemble(w), StructureRecord.Exchange.TAKEN, SEED, QuarterTurn.NONE);
            World after = crash(old, w.cells, r);
            Optional<StructureRecord<String>> fixed = StructureRecovery.recover(after, rec);
            assertEveryBlockExistsOnce(after, fixed);
            fixed.ifPresent(f -> assertNull(f.pending()));
        }
    }

    @Test
    void crashAfterDisassemblyKeepsEachBlockOnce() {
        Random r = new Random(2);
        for (int i = 0; i < 200; i++) {
            World w = world();
            AssembledStructure<String> s = assemble(w);
            Map<GridPos, String> old = new HashMap<>(w.cells);
            AssembledStructure<String> copy = StructureRecord.copyOf(s);
            GridPos o = new GridPos(r.nextInt(40), 5, r.nextInt(40));
            QuarterTurn t = QuarterTurn.values()[r.nextInt(4)];
            assertEquals(DisassemblyResult.Status.PLACED, StructureAssembler.disassemble(w, s, o, t).status());
            assertFalse(copy.released());
            StructureRecord<String> rec = record(copy, StructureRecord.Exchange.PLACED, o, t);
            assertFalse(rec.owned());
            World after = crash(old, w.cells, r);
            assertEveryBlockExistsOnce(after, StructureRecovery.recover(after, rec));
        }
    }

    @Test
    void cleanRestartChangesNothing() {
        World w = world();
        StructureRecord<String> rec = record(assemble(w), StructureRecord.Exchange.TAKEN, SEED, QuarterTurn.NONE);
        assertEquals(36, StructureRecovery.recover(w, rec).orElseThrow().structure().parts().size());
        StructureRecord<String> done = new StructureRecord<>(rec.structure(), rec.state(), null);
        assertSame(done, StructureRecovery.recover(world(), done).orElseThrow()); // confirmado: nem olha o mundo
    }

    @Test
    void exchangesAreConfirmedAfterTwoSaves() {
        World w = world();
        AssembledStructure<String> s = assemble(w);
        StructureRecord<String> taken = record(s, StructureRecord.Exchange.TAKEN, SEED, QuarterTurn.NONE);
        assertFalse(taken.onWorldSaved());
        assertNotNull(taken.pending());
        assertFalse(taken.onWorldSaved());
        assertNull(taken.pending());
        assertFalse(taken.onWorldSaved()); // continua existindo
        assertTrue(taken.owned());
        StructureRecord<String> placed = record(StructureRecord.copyOf(s), StructureRecord.Exchange.PLACED, SEED, QuarterTurn.HALF);
        assertFalse(placed.onWorldSaved());
        assertTrue(placed.onWorldSaved()); // terminou: apagar
    }
}
