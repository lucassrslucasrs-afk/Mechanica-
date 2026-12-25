package com.mechanica.mechanical.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DriveBarTest {
    private static final GridPos START = new GridPos(0, 0, 0);

    private static DriveBar.Problem check(BeltKind kind, int x, int y, int z, Face out, Face farOut) {
        return DriveBar.check(kind, new GridPos(x, y, z), out, farOut);
    }

    @Test
    void eachBarHasItsReach() {
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.BAR, 5, 0, 0, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.TOO_FAR, check(BeltKind.BAR, 6, 0, 0, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.REINFORCED_BAR, 10, 0, 0, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.TOO_FAR, check(BeltKind.REINFORCED_BAR, 9, 5, 0, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.HEAVY_BAR, 12, 6, 6, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.TOO_FAR, check(BeltKind.HEAVY_BAR, 16, 0, 0, Face.EAST, Face.WEST));
    }

    @Test
    void diagonalsAndCornersPassButNotSharpBends() {
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.BAR, 3, 0, 3, Face.EAST, Face.WEST), "45 graus");
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.BAR, 2, 2, 2, Face.EAST, Face.WEST), "nas tres direcoes");
        assertEquals(DriveBar.Problem.NONE, check(BeltKind.BAR, 3, 0, 3, Face.EAST, Face.NORTH), "muda de direcao");
        assertEquals(DriveBar.Problem.TOO_BENT, check(BeltKind.BAR, 1, 0, 3, Face.EAST, Face.WEST));
        assertEquals(DriveBar.Problem.TOO_BENT, check(BeltKind.BAR, 3, 0, 0, Face.EAST, Face.EAST), "o segundo de costas");
        assertEquals(DriveBar.Problem.TOO_BENT, check(BeltKind.BAR, 0, 0, 0, Face.EAST, Face.WEST));
    }

    /** Quem olha por tras do primeiro e pela frente do ultimo ve o mesmo sentido. */
    @Test
    void theBarKeepsTheSense() {
        assertEquals(1.0, DriveBar.ratio(Face.EAST, Face.WEST));
        assertEquals(1.0, DriveBar.ratio(Face.EAST, Face.NORTH));
        assertEquals(-1.0, DriveBar.ratio(Face.EAST, Face.SOUTH));
        for (Face a : Face.values()) {
            for (Face b : Face.values()) {
                assertEquals(DriveBar.ratio(a, b), DriveBar.ratio(b, a));
                if (a.axis() != b.axis()) { // o mesmo que uma curva entre as costas dos dois
                    assertEquals(Corner.between(a.opposite(), b.opposite()).ratio(), DriveBar.ratio(a, b), a + " " + b);
                }
            }
        }
    }

    /** Num veiculo vale a mesma regra. */
    @Test
    void vehiclesFollowTheBar() {
        GridPos far = new GridPos(3, 1, 3);
        Map<GridPos, DriveTrace.Node> nodes = new HashMap<>();
        nodes.put(START, new DriveTrace.Node(Map.of(Face.WEST, Transmission.DIRECT), null, far, 0.99, Face.EAST));
        nodes.put(far, new DriveTrace.Node(Map.of(Face.NORTH, Transmission.DIRECT), null, START, 0.99, Face.SOUTH));
        DriveTrace.Cluster c = DriveTrace.from(START, nodes::get, 10);
        assertEquals(new DriveTrace.Turn(-1.0, 0.99), c.turns().get(far));
        assertFalse(c.jammed());
    }
}
