package com.mechanica.structures;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.physics.body.BodyState;
import com.mechanica.physics.body.MassProperties;
import com.mechanica.physics.body.RigidBody;
import com.mechanica.structures.assembly.AssembledStructure;
import com.mechanica.structures.assembly.QuarterTurn;
import com.mechanica.structures.body.BlockMass;
import com.mechanica.structures.body.StructureBody;
import com.mechanica.structures.selection.BlockTraits;
import com.mechanica.structures.selection.GridPos;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class StructureBodyTest {
    private static AssembledStructure<String> structure() {
        TreeMap<GridPos, AssembledStructure.Part<String>> parts = new TreeMap<>();
        for (int x = -2; x <= 3; x++) {
            parts.put(new GridPos(x, 0, 0), new AssembledStructure.Part<>(BlockTraits.ordinary(500, 1), "chassi"));
        }
        parts.put(new GridPos(3, 1, 0), new AssembledStructure.Part<>(BlockTraits.ordinary(7870, 2), "ferro"));
        parts.put(new GridPos(0, 0, 1), new AssembledStructure.Part<>(BlockTraits.ordinary(700, 3), "madeira"));
        return new AssembledStructure<>(UUID.randomUUID(), parts, Set.of());
    }

    @Test
    void theBodyStartsExactlyWhereTheBlocksWere() {
        AssembledStructure<String> s = structure();
        GridPos o = new GridPos(100, 64, -20);
        RigidBody b = StructureBody.create(s, o);
        assertEquals(s.massKg(), b.massKg(), 1e-9);
        for (GridPos p : s.parts().keySet()) {
            Vector3d w = b.toWorld(new Vector3d(p.x(), p.y(), p.z()), new Vector3d());
            assertTrue(w.distance(new Vector3d(100 + p.x(), 64 + p.y(), -20 + p.z())) < 1e-9);
        }
        assertTrue(b.mass().center().x() > 1.5); // puxado para o bloco de ferro
        StructureBody.Alignment a = StructureBody.align(b);
        assertEquals(o, a.origin());
        assertEquals(QuarterTurn.NONE, a.turn());
        assertEquals(0, a.angleErrorRad(), 1e-7);
        assertEquals(0, a.offsetMeters(), 1e-9);
    }

    /** O giro continuo do corpo e o giro da grade na desmontagem levam cada bloco ao mesmo lugar. */
    @Test
    void bodyRotationAgreesWithGridRotation() {
        AssembledStructure<String> s = structure();
        for (QuarterTurn turn : QuarterTurn.values()) {
            RigidBody b = StructureBody.create(s, new GridPos(0, 0, 0));
            RigidBody t = new RigidBody(b.mass(), new BodyState(new Vector3d(50.3, 70.1, -8.2), StructureBody.rotation(turn), new Vector3d(), new Vector3d()));
            StructureBody.Alignment a = StructureBody.align(t);
            assertEquals(turn, a.turn());
            assertEquals(0, a.angleErrorRad(), 1e-7);
            for (GridPos p : s.parts().keySet()) {
                GridPos g = turn.rotate(p);
                Vector3d center = t.toWorld(new Vector3d(p.x() + 0.5, p.y() + 0.5, p.z() + 0.5), new Vector3d());
                Vector3d cell = new Vector3d(a.origin().x() + g.x() + 0.5, a.origin().y() + g.y() + 0.5, a.origin().z() + g.z() + 0.5);
                assertEquals(a.offsetMeters(), center.distance(cell), 1e-9); // todos deslocados igual, menos de meia diagonal
            }
            assertTrue(a.offsetMeters() <= Math.sqrt(0.75) + 1e-9);
        }
    }

    @Test
    void misalignmentIsMeasured() {
        RigidBody b = StructureBody.create(structure(), new GridPos(0, 0, 0));
        Quaterniond q = new Quaterniond().fromAxisAngleRad(1, 0, 0, 0.3).mul(StructureBody.rotation(QuarterTurn.HALF));
        RigidBody tilted = new RigidBody(b.mass(), new BodyState(new Vector3d(), new Quaterniond(-q.x, -q.y, -q.z, -q.w), new Vector3d(), new Vector3d()));
        StructureBody.Alignment a = StructureBody.align(tilted);
        assertEquals(QuarterTurn.HALF, a.turn());
        assertEquals(0.3, a.angleErrorRad(), 1e-9);
    }

    @Test
    void blockMassUsesDensityAndVolume() {
        assertEquals(7870, BlockMass.of(7870, 1), 0);
        assertEquals(3935, BlockMass.of(7870, 0.5), 1e-9);
        assertTrue(BlockMass.of(700, 0) > 0);
        assertEquals(700, BlockMass.of(700, 3), 0); // formas sobrepostas nao passam de um bloco
        assertTrue(BlockMass.estimatedDensity(1.5) > BlockMass.estimatedDensity(0.5));
        assertEquals(5000, BlockMass.estimatedDensity(50), 0);
        assertTrue(BlockMass.estimatedDensity(-1) > 0);
        assertThrows(IllegalArgumentException.class, () -> BlockMass.of(0, 1));
    }

    @Test
    void aFallenBodyStandsUpWithoutTurning() {
        MassProperties.Accumulator sum = new MassProperties.Accumulator();
        for (int z = 0; z < 5; z++) {
            sum.addBlock(100, 0.5, 2.5, z + 0.5);
        }
        MassProperties mass = sum.build();
        RigidBody fallen = new RigidBody(mass, new BodyState(new Vector3d(10, 3, 20), new Quaterniond().fromAxisAngleRad(0, 1, 0, 0.7).mul(new Quaterniond().fromAxisAngleRad(0, 0, 1, 2.5)), new Vector3d(), new Vector3d()));
        assertEquals(2.5, StructureBody.align(fallen).tiltRad(), 1e-9);
        Vector3d nose = fallen.orientation().transform(new Vector3d(0, 0, 1));
        RigidBody up = new RigidBody(mass, StructureBody.upright(fallen, new Vector3d(0, 0, 1), 2, 7.0));
        assertEquals(0.0, StructureBody.align(up).tiltRad(), 1e-7);
        assertTrue(up.orientation().transform(new Vector3d(0, 0, 1)).distance(nose) < 1e-9);
        assertEquals(7.0, up.toWorld(new Vector3d(0, 2, 0), new Vector3d()).y, 1e-9);
    }
}
