package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.config.ServerSettings;
import com.mechanica.structures.selection.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StructureSelectorTest {
    private static final StructureLimits LIMITS = new StructureLimits(2000, 1e8, 64);
    private static final BlockTraits WOOD = BlockTraits.ordinary(700, 1);
    private static final BlockTraits FRAME = BlockTraits.ordinary(500, 2).withRole(StructureRole.FRAME);
    private static final BlockTraits DIRT = BlockTraits.ordinary(1500, 3).withMobility(Mobility.TERRAIN);
    private static final BlockTraits BEDROCK = new BlockTraits(Mobility.IMMOVABLE, StructureRole.ORDINARY, 0, null, null, false, 4);
    private static final BlockTraits JOINT = new BlockTraits(Mobility.JOINT, StructureRole.ORDINARY, 0, null, null, false, 5);

    private static final class World implements StructureView {
        final Map<GridPos, BlockTraits> blocks = new HashMap<>();
        int unloadedFromX = Integer.MAX_VALUE;
        int reads;

        World put(int x, int y, int z, BlockTraits t) {
            blocks.put(new GridPos(x, y, z), t);
            return this;
        }

        World fill(GridBox b, BlockTraits t) {
            for (int x = b.min().x(); x <= b.max().x(); x++) {
                for (int y = b.min().y(); y <= b.max().y(); y++) {
                    for (int z = b.min().z(); z <= b.max().z(); z++) {
                        put(x, y, z, t);
                    }
                }
            }
            return this;
        }

        @Override
        public boolean isLoaded(GridPos p) {
            return p.x() < unloadedFromX;
        }

        @Override
        public BlockTraits traits(GridPos p) {
            assertTrue(isLoaded(p), "leu chunk descarregado");
            reads++;
            return blocks.getOrDefault(p, BlockTraits.AIR);
        }
    }

    private static GridPos at(int x, int y, int z) {
        return new GridPos(x, y, z);
    }

    private static GridBox box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return new GridBox(at(x0, y0, z0), at(x1, y1, z1));
    }

    private static StructureSelection select(World w, GridPos seed, SelectionMode mode) {
        return StructureSelector.select(w, SelectionRequest.of(seed, mode, LIMITS));
    }

    private static SelectionRequest request(GridPos seed, SelectionMode mode, Set<GridPos> excluded, Set<Bond> bonds, GridBox region) {
        return new SelectionRequest(seed, mode, excluded, bonds, region, LIMITS, Set.of());
    }

    /** Carro de chassi com carroceria, apoiado em terra. */
    private static World car() {
        return new World().fill(box(-10, -1, -10, 20, -1, 20), DIRT)
                .fill(box(0, 0, 0, 4, 0, 2), FRAME)
                .fill(box(0, 1, 0, 4, 1, 2), WOOD);
    }

    @Test
    void frameCollectsWhatTouchesItButNotTheGround() {
        StructureSelection s = select(car(), at(0, 0, 0), SelectionMode.FRAME);
        assertTrue(s.valid());
        assertEquals(30, s.blocks().size());
        assertEquals(15 * 500 + 15 * 700, s.massKg(), 1e-9);
        assertEquals(box(0, 0, 0, 4, 1, 2), s.bounds());
        assertEquals(15, s.roles().get(StructureRole.FRAME).intValue());
        assertTrue(s.issues().isEmpty());
        assertTrue(s.blocks().keySet().stream().allMatch(p -> p.y() >= 0));
    }

    /** Uma polia na outra ponta da correia, com o que esta preso nela. */
    @Test
    void blocksApartGoAlongWithinTheRegion() {
        World w = car().put(8, 1, 1, WOOD).put(9, 1, 1, FRAME).put(2, 5, 1, WOOD);
        SelectionRequest plain = request(at(0, 0, 0), SelectionMode.FRAME, Set.of(), Set.of(), box(-5, 0, -5, 12, 3, 12));
        StructureSelection s = StructureSelector.select(w, plain.withLinks(Set.of(new Bond(at(8, 1, 1), Face.EAST))).withAlong(Set.of(at(8, 1, 1), at(2, 5, 1), at(7, 0, 7))));
        assertEquals(32, s.blocks().size()); // fora da regiao ou no ar, nao
        assertEquals(box(0, 0, 0, 9, 1, 2), s.bounds());
        assertEquals(30, StructureSelector.select(w, plain).blocks().size());
    }

    @Test
    void anAdjacentHouseIsNotCaptured() {
        World w = car().fill(box(5, 0, 0, 12, 6, 12), WOOD); // casa macica encostada
        StructureSelection s = select(w, at(0, 0, 0), SelectionMode.FRAME);
        // so os 3 blocos da parede que tocam o chassi
        assertEquals(33, s.blocks().size());
        assertTrue(s.valid());
        SelectionIssue warn = s.issues().stream().filter(i -> i.kind() == SelectionIssue.Kind.LEAVES_NEIGHBORS).findFirst().orElseThrow();
        assertTrue(warn.count() >= 3);
        // com exclusao, o carro sai limpo
        StructureSelection clean = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.FRAME,
                Set.of(at(5, 0, 0), at(5, 0, 1), at(5, 0, 2)), Set.of(), null));
        assertEquals(30, clean.blocks().size());
        // no modo conectado a casa inteira viria junto; a regiao segura isso
        assertEquals(30 + 8 * 7 * 13, select(w, at(0, 0, 0), SelectionMode.CONNECTED).blocks().size());
        StructureSelection region = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.CONNECTED, Set.of(), Set.of(),
                box(0, 0, 0, 4, 3, 2)));
        assertEquals(30, region.blocks().size());
        assertTrue(region.has(SelectionIssue.Kind.LEAVES_NEIGHBORS));
    }

    @Test
    void anySeedInsideGivesTheSameStructure() {
        World w = car().put(2, 2, 1, WOOD.withSupport(Face.DOWN)); // tocha em cima
        StructureSelection first = select(w, at(0, 0, 0), SelectionMode.FRAME);
        assertEquals(31, first.blocks().size());
        for (GridPos p : first.blocks().keySet()) {
            assertTrue(first.sameBlocksAs(select(w, p, SelectionMode.FRAME)), "" + p);
        }
    }

    @Test
    void hugeBuildsStopAtTheLimitWithBoundedCost() {
        World w = new World().fill(box(0, 0, 0, 59, 59, 59), WOOD); // 216 mil blocos
        StructureSelection s = StructureSelector.select(w, SelectionRequest.of(at(0, 0, 0), SelectionMode.CONNECTED,
                new StructureLimits(1000, 1e12, 64)));
        assertFalse(s.valid());
        assertTrue(s.has(SelectionIssue.Kind.TOO_MANY_BLOCKS));
        assertEquals(1000, s.blocks().size());
        assertTrue(w.reads < 7000, "leituras: " + w.reads);
        // exatamente no limite ainda vale
        World small = new World().fill(box(0, 0, 0, 9, 9, 9), WOOD);
        assertTrue(StructureSelector.select(small, SelectionRequest.of(at(0, 0, 0), SelectionMode.CONNECTED,
                new StructureLimits(1000, 1e12, 10))).valid());
    }

    @Test
    void sizeAndMassLimitsBlockAssembly() {
        World beam = new World().fill(box(0, 0, 0, 100, 0, 0), FRAME);
        StructureSelection s = select(beam, at(50, 0, 0), SelectionMode.FRAME);
        assertTrue(s.has(SelectionIssue.Kind.TOO_LARGE));
        assertFalse(s.valid());
        assertTrue(s.bounds().extent() <= 64);
        StructureSelection heavy = StructureSelector.select(car(), SelectionRequest.of(at(0, 0, 0), SelectionMode.FRAME,
                new StructureLimits(100, 17_999, 64)));
        assertTrue(heavy.has(SelectionIssue.Kind.TOO_HEAVY));
        assertFalse(heavy.valid());
        assertEquals(18_000, heavy.massKg(), 1e-9); // informa a massa real
    }

    @Test
    void immovableBlocksOnlyBlockWhenFastened() {
        World w = car().fill(box(0, -1, 0, 4, -1, 2), BEDROCK);
        assertTrue(select(w, at(0, 0, 0), SelectionMode.FRAME).valid()); // pousado sobre bedrock: ok
        StructureSelection glued = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.FRAME, Set.of(),
                Set.of(new Bond(at(1, 0, 1), Face.DOWN)), null));
        assertFalse(glued.valid());
        assertTrue(glued.has(SelectionIssue.Kind.HELD_BY_IMMOVABLE));
        assertTrue(select(w, at(0, -1, 0), SelectionMode.FRAME).has(SelectionIssue.Kind.INVALID_SEED));
        assertTrue(select(w, at(0, 9, 0), SelectionMode.FRAME).has(SelectionIssue.Kind.INVALID_SEED)); // ar
    }

    @Test
    void glueJoinsOrdinaryBlocksAndTerrainOnPurpose() {
        World w = new World().put(0, 0, 0, WOOD).put(1, 0, 0, WOOD).put(2, 0, 0, WOOD).put(0, -1, 0, DIRT);
        assertEquals(1, select(w, at(0, 0, 0), SelectionMode.FRAME).blocks().size());
        Set<Bond> bonds = Set.of(new Bond(at(1, 0, 0), Face.WEST), new Bond(at(0, 0, 0), Face.DOWN));
        StructureSelection s = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.FRAME, Set.of(), bonds, null));
        assertEquals(Set.of(at(0, 0, 0), at(1, 0, 0), at(0, -1, 0)), s.blocks().keySet());
        assertEquals(new Bond(at(0, 0, 0), Face.EAST), new Bond(at(1, 0, 0), Face.WEST));
        // no modo conectado a terra continua de fora sem cola
        assertEquals(3, select(w, at(0, 0, 0), SelectionMode.CONNECTED).blocks().size());
    }

    @Test
    void jointsStayInTheWorld() {
        World w = new World().put(0, 0, 0, WOOD).put(0, 1, 0, JOINT).put(0, 2, 0, FRAME).put(0, 3, 0, WOOD);
        StructureSelection s = select(w, at(0, 2, 0), SelectionMode.CONNECTED);
        assertEquals(Set.of(at(0, 2, 0), at(0, 3, 0)), s.blocks().keySet());
        assertTrue(s.valid());
    }

    @Test
    void halvesComeTogetherOrNotAtAll() {
        World w = new World().put(0, 0, 0, FRAME)
                .put(0, 1, 0, WOOD.withPartner(Face.UP).withSupport(Face.DOWN))
                .put(0, 2, 0, WOOD.withPartner(Face.DOWN).withSupport(Face.DOWN));
        assertEquals(3, select(w, at(0, 0, 0), SelectionMode.FRAME).blocks().size());
        assertEquals(3, select(w, at(0, 2, 0), SelectionMode.FRAME).blocks().size());
        StructureSelection cut = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.FRAME, Set.of(at(0, 2, 0)), Set.of(), null));
        assertFalse(cut.valid());
        assertTrue(cut.has(SelectionIssue.Kind.SPLIT_BLOCK));
        // metade declarada so por um lado (base de pistao -> cabeca) tambem vale
        World piston = new World().put(0, 0, 0, WOOD.withPartner(Face.EAST)).put(1, 0, 0, WOOD);
        assertEquals(2, select(piston, at(1, 0, 0), SelectionMode.FRAME).blocks().size());
    }

    @Test
    void attachedBlocksFollowTheirSupportOnly() {
        World w = new World().put(0, 0, 0, FRAME).put(1, 0, 0, WOOD)
                .put(1, 1, 0, WOOD.withSupport(Face.DOWN)) // tocha sobre a madeira
                .put(0, 0, 1, WOOD.withSupport(Face.SOUTH)) // presa na parede vizinha, so encosta no chassi
                .put(0, 0, 2, WOOD);
        StructureSelection s = select(w, at(0, 0, 0), SelectionMode.FRAME);
        assertEquals(Set.of(at(0, 0, 0), at(1, 0, 0), at(1, 1, 0)), s.blocks().keySet());
        // excluir o apoio avisa que a tocha cai
        StructureSelection t = StructureSelector.select(w, request(at(0, 0, 0), SelectionMode.FRAME, Set.of(at(1, 1, 0)), Set.of(), null));
        assertTrue(t.valid());
        assertTrue(t.has(SelectionIssue.Kind.LOSES_SUPPORT));
    }

    @Test
    void unloadedChunksPreventAssemblyWithoutBeingRead() {
        World w = car();
        w.unloadedFromX = 3; // o carro continua do outro lado
        StructureSelection s = select(w, at(0, 0, 0), SelectionMode.FRAME);
        assertFalse(s.valid());
        assertTrue(s.has(SelectionIssue.Kind.UNLOADED));
    }

    @Test
    void requiredRolesAndWaterAreReported() {
        World w = car();
        SelectionRequest r = new SelectionRequest(at(0, 0, 0), SelectionMode.FRAME, Set.of(), Set.of(), null, LIMITS, Set.of(StructureRole.CONTROLLER));
        StructureSelection s = StructureSelector.select(w, r);
        assertFalse(s.valid());
        assertTrue(s.has(SelectionIssue.Kind.MISSING_ROLE));
        w.put(1, 1, 1, new BlockTraits(Mobility.MOVABLE, StructureRole.CONTROLLER, 50, null, null, true, 9));
        StructureSelection ok = StructureSelector.select(w, r);
        assertTrue(ok.valid());
        assertTrue(ok.has(SelectionIssue.Kind.LOSES_WATER));
    }

    @Test
    void changesAfterThePreviewAreDetected() {
        World w = car();
        StructureSelection preview = select(w, at(0, 0, 0), SelectionMode.FRAME);
        assertTrue(preview.sameBlocksAs(select(w, at(0, 0, 0), SelectionMode.FRAME)));
        w.put(1, 1, 1, BlockTraits.ordinary(700, 77)); // mesmo peso, outro estado
        assertFalse(preview.sameBlocksAs(select(w, at(0, 0, 0), SelectionMode.FRAME)));
        w.put(1, 1, 1, WOOD);
        w.blocks.remove(at(4, 1, 2));
        assertFalse(preview.sameBlocksAs(select(w, at(0, 0, 0), SelectionMode.FRAME)));
    }

    /** Contra uma segunda implementacao: uniao por varredura repetida ate estabilizar. */
    @Test
    void randomWorldsMatchABruteForceSolution() {
        Random r = new Random(26);
        List<BlockTraits> kinds = List.of(WOOD, WOOD, FRAME, DIRT, BEDROCK, JOINT, WOOD.withSupport(Face.DOWN), WOOD.withSupport(Face.EAST));
        for (int trial = 0; trial < 300; trial++) {
            World w = new World();
            for (int x = 0; x < 6; x++) {
                for (int y = 0; y < 5; y++) {
                    for (int z = 0; z < 5; z++) {
                        if (r.nextInt(3) > 0) {
                            w.put(x, y, z, kinds.get(r.nextInt(kinds.size())));
                        }
                    }
                }
            }
            Set<GridPos> excluded = new HashSet<>();
            Set<Bond> bonds = new HashSet<>();
            for (int i = 0; i < 6; i++) {
                excluded.add(at(r.nextInt(6), r.nextInt(5), r.nextInt(5)));
                bonds.add(new Bond(at(r.nextInt(6), r.nextInt(5), r.nextInt(5)), Face.values()[r.nextInt(6)]));
            }
            SelectionMode mode = r.nextBoolean() ? SelectionMode.FRAME : SelectionMode.CONNECTED;
            GridPos seed = at(r.nextInt(6), r.nextInt(5), r.nextInt(5));
            StructureSelection s = StructureSelector.select(w, request(seed, mode, excluded, bonds, null));
            assertEquals(bruteForce(w, seed, mode, excluded, bonds), new HashSet<>(s.blocks().keySet()), "mundo " + trial);
        }
    }

    private static Set<GridPos> bruteForce(World w, GridPos seed, SelectionMode mode, Set<GridPos> excluded, Set<Bond> bonds) {
        Set<GridPos> in = new HashSet<>();
        if (moves(w, seed, excluded)) {
            in.add(seed);
        }
        boolean grew = true;
        while (grew) {
            grew = false;
            for (GridPos a : w.blocks.keySet()) {
                if (in.contains(a) || !moves(w, a, excluded)) {
                    continue;
                }
                for (Face f : Face.values()) {
                    GridPos b = a.relative(f);
                    if (!in.contains(b)) {
                        continue;
                    }
                    BlockTraits ta = w.blocks.get(a);
                    BlockTraits tb = w.blocks.get(b);
                    boolean glue = bonds.contains(new Bond(a, f)) || bonds.contains(new Bond(b, f.opposite()));
                    boolean terrain = ta.mobility() == Mobility.TERRAIN || tb.mobility() == Mobility.TERRAIN;
                    boolean hangs = ta.support() != null || tb.support() != null;
                    boolean rests = ta.support() == f || tb.support() == f.opposite();
                    boolean touch = mode == SelectionMode.CONNECTED || ta.role() == StructureRole.FRAME || tb.role() == StructureRole.FRAME;
                    if (glue || (!terrain && (hangs ? rests : touch))) {
                        in.add(a);
                        grew = true;
                        break;
                    }
                }
            }
        }
        return in;
    }

    private static boolean moves(World w, GridPos p, Set<GridPos> excluded) {
        BlockTraits t = w.blocks.get(p);
        return t != null && !excluded.contains(p) && (t.mobility() == Mobility.MOVABLE || t.mobility() == Mobility.TERRAIN);
    }

    @Test
    void limitsComeFromTheServerSettings() {
        StructureLimits l = StructureLimits.of(ServerSettings.defaults());
        assertEquals(2048, l.maxBlocks());
        assertEquals(1e7, l.maxMassKg(), 1e-6);
        assertEquals(64, l.maxExtent());
        ServerSettings d = ServerSettings.defaults();
        assertThrows(IllegalArgumentException.class, () -> new ServerSettings(d.ambientTemperatureKelvin(), d.difficulty(), 10, 4096, 1, 100, 64, 10));
        assertThrows(IllegalArgumentException.class, () -> new ServerSettings(d.ambientTemperatureKelvin(), d.difficulty(), 10, 4096, 100, 1, 64, 10));
        assertThrows(IllegalArgumentException.class, () -> new ServerSettings(d.ambientTemperatureKelvin(), d.difficulty(), 10, 4096, 100, 100, 1, 10));
        assertThrows(IllegalArgumentException.class, () -> new ServerSettings(d.ambientTemperatureKelvin(), d.difficulty(), 10, 4096, 100, 100, 64, 0));
        assertEquals(10, d.structureWeightPercent());
        assertThrows(IllegalArgumentException.class, () -> new StructureLimits(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> BlockTraits.ordinary(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new GridBox(at(1, 0, 0), at(0, 0, 0)));
    }
}
