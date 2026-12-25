package com.mechanica.mechanical.grid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.structures.selection.Bond;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DriveTraceTest {
    private static final GridPos START = new GridPos(0, 0, 0);

    private static Map<Face, Transmission> along(Axis axis) {
        Map<Face, Transmission> out = new EnumMap<>(Face.class);
        for (Face f : Face.values()) {
            if (f.axis() == axis) {
                out.put(f, Transmission.DIRECT);
            }
        }
        return out;
    }

    private static DriveTrace.Node random(Random r) {
        Axis axis = r.nextInt(8) > 0 ? Axis.X : Axis.values()[r.nextInt(3)]; // quase tudo no mesmo sentido, para se ligar
        Map<Face, Transmission> ends = along(axis);
        Cog cog = null;
        switch (r.nextInt(7)) {
            case 0, 6 -> cog = new Cog(axis, Cog.Size.SMALL);
            case 1 -> cog = new Cog(axis, Cog.Size.LARGE);
            case 2 -> ends.put(ends.keySet().iterator().next(), new Transmission(-1.0, 0.97, true));
            case 3 -> {
                Face in = Face.values()[r.nextInt(6)];
                Face out = Face.values()[r.nextInt(6)];
                if (in.axis() != out.axis()) {
                    ends.clear();
                    ends.put(in, Transmission.DIRECT);
                    ends.put(out, Corner.between(in, out));
                }
            }
            default -> { }
        }
        return new DriveTrace.Node(ends, cog, null, 1.0, null);
    }

    /** Nos mesmos blocos, a rede do mundo e o rastreio concordam sobre quem gira com quem, em que razao, e quando trava. */
    @Test
    void agreesWithTheWorldNetwork() {
        Random r = new Random(11);
        int large = 0;
        int jams = 0;
        for (int round = 0; round < 3000; round++) {
            ShaftGrid grid = new ShaftGrid(1000);
            Map<GridPos, DriveTrace.Node> nodes = new HashMap<>();
            for (int i = 0; i < 27; i++) {
                if (i == 0 || r.nextInt(5) > 0) {
                    GridPos pos = new GridPos(i % 3, i / 3 % 3, i / 9);
                    DriveTrace.Node n = random(r);
                    nodes.put(pos, n);
                    grid.add(pos, NodeSpec.passive(), n.ends().keySet(), n.ends(), n.cog());
                }
            }
            DriveTrace.Cluster c = DriveTrace.from(START, nodes::get, 100);
            Map<GridPos, Double> expected = new HashMap<>(Map.of(START, 1.0));
            boolean jammed = false;
            ArrayDeque<GridPos> open = new ArrayDeque<>(List.of(START));
            while (!open.isEmpty()) {
                GridPos pos = open.poll();
                for (Map.Entry<GridPos, Double> e : grid.speedRatios(pos).entrySet()) {
                    double ratio = expected.get(pos) / e.getValue();
                    Double known = expected.putIfAbsent(e.getKey(), ratio);
                    if (known == null) {
                        open.add(e.getKey());
                    } else {
                        jammed |= Math.abs(known - ratio) > 1.0e-6 * Math.abs(ratio);
                    }
                }
            }
            assertEquals(expected.keySet(), c.turns().keySet());
            assertEquals(jammed, c.jammed());
            if (!jammed) {
                expected.forEach((pos, ratio) -> assertEquals(ratio, c.turns().get(pos).ratio(), 1.0e-9));
            }
            large += expected.size() > 4 ? 1 : 0;
            jams += jammed ? 1 : 0;
        }
        assertTrue(large > 100 && jams > 20, large + " " + jams);
    }

    @Test
    void beltsReachFarAndTheLimitStopsTheSearch() {
        Map<GridPos, DriveTrace.Node> nodes = new HashMap<>();
        GridPos far = new GridPos(0, 5, 0);
        nodes.put(START, new DriveTrace.Node(along(Axis.X), null, far, 0.95, null));
        nodes.put(far, new DriveTrace.Node(along(Axis.X), null, START, 0.95, null));
        for (int x = 1; x <= 20; x++) {
            nodes.put(new GridPos(x, 5, 0), DriveTrace.Node.of(along(Axis.X)));
        }
        DriveTrace.Cluster c = DriveTrace.from(START, nodes::get, 100);
        assertEquals(22, c.turns().size());
        assertEquals(new DriveTrace.Turn(1.0, 0.95), c.turns().get(new GridPos(20, 5, 0)));
        assertTrue(c.joints().contains(new Bond(far, Face.EAST)));
        assertEquals(20, c.joints().size()); // a correia nao encosta um bloco no outro
        assertEquals(10, DriveTrace.from(START, nodes::get, 10).turns().size());
        nodes.put(far, DriveTrace.Node.of(along(Axis.X))); // correia tirada de um lado
        assertFalse(DriveTrace.from(START, nodes::get, 100).turns().containsKey(far));
    }
}
