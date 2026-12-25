package com.mechanica.mechanical.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.engine.EngineSpec;
import com.mechanica.mechanical.ClusterStatus;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.physics.power.LoadProfile;
import com.mechanica.structures.selection.GridPos;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GearTrainTest {
    private static final double LOAD = 40.0;

    private final ShaftGrid grid = new ShaftGrid(64);

    /** Motor em x = -1, ligado ao bloco da origem. */
    private void engine() {
        grid.add(at(-1, 0, 0), NodeSpec.source(EngineSpec.STANDARD.torque(), 20_000, 1).withInertia(20), Set.of(Face.EAST));
    }

    private static GridPos at(int x, int y, int z) {
        return new GridPos(x, y, z);
    }

    private void cog(GridPos pos, Cog.Size size) {
        cog(pos, size, null);
    }

    private void cog(GridPos pos, Cog.Size size, LoadProfile load) {
        grid.add(pos, NodeSpec.passive().withInertia(2).withLoad(load), Set.of(Face.WEST, Face.EAST), Map.of(), new Cog(Axis.X, size));
    }

    private double omega(GridPos pos) {
        return grid.state(pos).omega();
    }

    private void run() {
        for (int i = 0; i < 4000; i++) {
            grid.advance(0.05);
        }
    }

    @Test
    void meshedGearsTurnOppositeWays() {
        engine();
        cog(at(0, 0, 0), Cog.Size.SMALL);
        cog(at(0, 1, 0), Cog.Size.SMALL);
        run();
        assertTrue(omega(at(0, 0, 0)) > 10.0);
        assertEquals(-omega(at(0, 0, 0)), omega(at(0, 1, 0)), 1.0e-9);
        assertEquals(Map.of(at(-1, 0, 0), 1.0, at(0, 1, 0), -1.0), grid.speedRatios(at(0, 0, 0)));
    }

    /** Redutor: metade da rotacao, o dobro do torque menos a perda. */
    @Test
    void smallDrivesLargeAtHalfSpeedAndTwiceTheTorque() {
        engine();
        cog(at(0, 0, 0), Cog.Size.SMALL);
        cog(at(0, 1, 1), Cog.Size.LARGE, new LoadProfile(LOAD, 0, 0));
        run();
        assertEquals(-omega(at(0, 0, 0)) / 2.0, omega(at(0, 1, 1)), 1.0e-9);
        double loadWatts = LOAD * Math.abs(omega(at(0, 1, 1)));
        double engineWatts = grid.state(at(-1, 0, 0)).powerWatts();
        assertEquals(loadWatts / Cog.EFFICIENCY, engineWatts, 0.01 * engineWatts);
    }

    @Test
    void onlyMatchingTeethTouch() {
        cog(at(0, 0, 0), Cog.Size.SMALL);
        cog(at(0, 1, 1), Cog.Size.SMALL); // pequena com pequena na diagonal: longe demais
        cog(at(0, -1, 0), Cog.Size.LARGE); // grande ao lado: nao encaixa
        cog(at(1, 1, 0), Cog.Size.SMALL); // outro plano
        grid.add(at(0, 0, 1), NodeSpec.passive().withInertia(1), Set.of(Face.UP), Map.of(), new Cog(Axis.Y, Cog.Size.SMALL)); // outro eixo
        assertEquals(Map.of(), grid.speedRatios(at(0, 0, 0)));
    }

    /** Quatro em quadrado giram; um triangulo que pede dois sentidos para a mesma roda trava. */
    @Test
    void impossibleTrainsJam() {
        engine();
        for (GridPos p : List.of(at(0, 0, 0), at(0, 1, 0), at(0, 1, 1), at(0, 0, 1))) {
            cog(p, Cog.Size.SMALL);
        }
        run();
        assertTrue(omega(at(0, 1, 1)) > 10.0);
        // a grande encosta em uma pequena so; ligada por uma correia a outra que gira ao contrario, trava tudo
        cog(at(0, 2, 2), Cog.Size.LARGE);
        grid.connectBelt(at(0, 2, 2), at(0, 0, 0), 1.0, 1.0);
        run();
        assertEquals(ClusterStatus.JAMMED, grid.state(at(0, 0, 0)).status());
    }

    @Test
    void beltLinksDistantShaftsUntilOneLeaves() {
        engine();
        GridPos far = at(0, 5, 3);
        cog(at(0, 0, 0), Cog.Size.SMALL);
        assertFalse(grid.connectBelt(at(0, 0, 0), far, 1.0, 0.95));
        cog(far, Cog.Size.SMALL);
        assertTrue(grid.connectBelt(at(0, 0, 0), far, 1.0, 0.95));
        assertTrue(grid.connectBelt(far, at(0, 0, 0), 1.0, 0.95)); // as duas polias pedem a mesma correia
        run();
        assertEquals(omega(at(0, 0, 0)), omega(far), 1.0e-9);
        grid.disconnectBelt(far, at(0, 0, 0));
        assertEquals(Map.of(), grid.speedRatios(far));
        grid.connectBelt(at(0, 0, 0), far, 1.0, 0.95);
        grid.remove(far);
        run();
        assertEquals(Set.of(at(-1, 0, 0)), grid.speedRatios(at(0, 0, 0)).keySet());
    }

    /** Quatro juntas em quadrado, com eixos entre elas: a volta completa fecha no mesmo sentido. */
    @Test
    void cornersCloseALoopWithoutJamming() {
        corner(at(0, 0, 0), Face.EAST, Face.SOUTH);
        corner(at(1, 0, 0), Face.WEST, Face.SOUTH);
        corner(at(1, 0, 1), Face.NORTH, Face.WEST);
        corner(at(0, 0, 1), Face.EAST, Face.NORTH);
        run();
        assertTrue(grid.state(at(0, 0, 0)).status() != ClusterStatus.JAMMED);
        assertEquals(2, grid.speedRatios(at(0, 0, 0)).size());
    }

    private void corner(GridPos pos, Face a, Face b) {
        grid.add(pos, NodeSpec.passive().withInertia(1), Set.of(a, b), Map.of(b, Corner.between(a, b)));
    }

    /** Entra pelo oeste, sai por cima: quem segue o eixo ve o mesmo sentido nos dois. */
    @Test
    void cornerKeepsTheSenseAlongThePath() {
        assertEquals(1.0, Corner.between(Face.WEST, Face.UP).ratio()); // andando para +x e depois para +y
        assertEquals(-1.0, Corner.between(Face.WEST, Face.DOWN).ratio());
        assertEquals(1.0, Corner.between(Face.WEST, Face.EAST).ratio()); // reto: nada muda
    }

    @Test
    void reverserTurnsTheOutputBack() {
        engine();
        grid.add(at(0, 0, 0), NodeSpec.passive().withInertia(1), Set.of(Face.WEST, Face.EAST), Map.of(Face.EAST, new Transmission(-1.0, 0.97, true)));
        grid.add(at(1, 0, 0), NodeSpec.passive().withInertia(1), Set.of(Face.WEST));
        run();
        assertTrue(omega(at(0, 0, 0)) > 10.0);
        assertEquals(-omega(at(0, 0, 0)), omega(at(1, 0, 0)), 1.0e-9);
    }
}
