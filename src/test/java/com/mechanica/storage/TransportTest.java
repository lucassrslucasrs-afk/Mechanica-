package com.mechanica.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.mechanical.NodeSpec;
import com.mechanica.mechanical.grid.ShaftGrid;
import com.mechanica.physics.power.TorqueSource;
import com.mechanica.storage.transport.*;
import com.mechanica.structures.selection.GridPos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TransportTest {
    private static List<Belt<Integer>> line(int n) {
        List<Belt<Integer>> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new Belt<>());
        }
        return out;
    }

    private static Belt.Exit<Integer> into(Belt<Integer> next, long tick) {
        return (item, over) -> next.enter(item, 0, over, tick) ? null : item;
    }

    private static void checkSpacing(Belt<Integer> b) {
        List<Belt.Parcel<Integer>> p = b.parcels();
        assertTrue(p.size() <= Belt.CAPACITY);
        for (int i = 1; i < p.size(); i++) {
            assertTrue(p.get(i - 1).position() - p.get(i).position() >= Belt.SPACING - 1e-9);
        }
    }

    /** Nada some, nada se repete e a ordem se mantem, com qualquer ordem de atualizacao dos blocos. */
    @Test
    void longLineKeepsEveryParcelInOrder() {
        Random r = new Random(46);
        for (int round = 0; round < 30; round++) {
            List<Belt<Integer>> line = line(12);
            List<Integer> order = new ArrayList<>(IntStream.range(0, 12).boxed().toList());
            Collections.shuffle(order, r);
            List<Integer> out = new ArrayList<>();
            int sent = 0;
            for (long t = 0; t < 1500; t++) {
                long tick = t;
                boolean open = r.nextInt(3) > 0;
                double d = r.nextDouble() * 0.2;
                if (sent < 60 && line.get(0).enter(sent, 0, 0, t)) {
                    sent++;
                }
                for (int i : order) {
                    line.get(i).advance(d, tick, i == 11 ? (item, over) -> open ? take(out, item) : item : into(line.get(i + 1), tick));
                    checkSpacing(line.get(i));
                }
            }
            assertEquals(IntStream.range(0, 60).boxed().toList(), out);
        }
    }

    private static Integer take(List<Integer> out, Integer item) {
        out.add(item);
        return null;
    }

    @Test
    void travelTimeDoesNotDependOnUpdateOrder() {
        int[] arrival = new int[2];
        for (int reversed = 0; reversed < 2; reversed++) {
            List<Belt<Integer>> line = line(10);
            List<Integer> out = new ArrayList<>();
            line.get(0).enter(1, 0, 0, -1);
            int t = 0;
            for (; out.isEmpty(); t++) {
                long tick = t;
                for (int k = 0; k < 10; k++) {
                    int i = reversed == 0 ? k : 9 - k;
                    line.get(i).advance(0.07, tick, i == 9 ? (item, over) -> take(out, item) : into(line.get(i + 1), tick));
                }
            }
            arrival[reversed] = t;
        }
        assertEquals(arrival[0], arrival[1]);
        assertEquals(10 / 0.07, arrival[0], 1.5); // 10 blocos na velocidade certa
    }

    @Test
    void blockedEndHoldsTheLineAndPartialDeliveryStays() {
        Belt<Integer> b = new Belt<>();
        for (int t = 0; t < 200; t++) {
            b.enter(t, 0, 0, t);
            b.advance(0.1, t, (item, over) -> item);
            checkSpacing(b);
        }
        assertEquals(Belt.CAPACITY, b.parcels().size());
        assertEquals(1.0, b.parcels().get(0).position(), 0.0);
        assertFalse(b.hasRoom(0.5));
        assertTrue(b.advance(0.1, 500, (item, over) -> 99)); // so uma parte coube
        assertEquals(99, b.parcels().get(0).item().intValue());
        assertFalse(b.advance(0.0, 501, (item, over) -> null)); // parada nao entrega
    }

    @Test
    void withdrawingFreesTheSpace() {
        Belt<Integer> b = new Belt<>();
        b.enter(5, 0.5, 0, 0);
        b.withdraw(b.parcels().get(0), 3);
        assertEquals(3, b.parcels().get(0).item().intValue());
        assertFalse(b.hasRoom(0.5));
        b.withdraw(b.parcels().get(0), null);
        assertTrue(b.isEmpty());
        assertTrue(b.hasRoom(0.5));
    }

    @Test
    void sideEntryWaitsForAGap() {
        Belt<Integer> b = new Belt<>();
        assertTrue(b.enter(1, 0.4, 0, 0));
        assertFalse(b.enter(2, 0.5, 0, 0));
        assertTrue(b.enter(3, 0, 0.1, 0));
        assertEquals(0.1, b.parcels().get(1).position(), 1e-12);
        assertThrows(IllegalArgumentException.class, () -> b.restore(1, 1.2));
    }

    @Test
    void splitterIsFairAndSkipsBlockedExits() {
        Map<Side, Integer> count = new EnumMap<>(Side.class);
        int turn = 0;
        for (int i = 0; i < 300; i++) {
            Side s = TransportKind.SPLITTER.exits(false, false, turn).get(0);
            count.merge(s, 1, Integer::sum);
            turn = TransportKind.turnAfter(s);
        }
        assertEquals(Map.of(Side.FRONT, 100, Side.LEFT, 100, Side.RIGHT, 100), count);
        count.clear();
        for (int i = 0; i < 300; i++) { // direita entupida
            Side s = TransportKind.SPLITTER.exits(false, false, turn).stream().filter(x -> x != Side.RIGHT).findFirst().orElseThrow();
            count.merge(s, 1, Integer::sum);
            turn = TransportKind.turnAfter(s);
        }
        assertEquals(Map.of(Side.FRONT, 150, Side.LEFT, 150), count);
    }

    @Test
    void routesNeverComeBackThroughTheEntrance() {
        assertEquals(List.of(Side.FRONT), TransportKind.SORTER.exits(false, true, 0));
        assertEquals(List.of(Side.LEFT, Side.RIGHT), TransportKind.SORTER.exits(false, false, 0));
        assertEquals(List.of(Side.ABOVE), TransportKind.ELEVATOR.exits(true, false, 0));
        assertEquals(List.of(Side.FRONT), TransportKind.ELEVATOR.exits(false, false, 0));
        for (TransportKind k : TransportKind.values()) {
            for (boolean b : new boolean[] {true, false}) {
                for (Side s : k.exits(b, b, 1)) {
                    assertTrue(k == TransportKind.ELEVATOR && s == Side.FRONT || k.entry(s) == TransportKind.REFUSED, k + " " + s);
                }
            }
        }
    }

    /** O elevador gasta o que a fisica manda: massa x g x altura. */
    @Test
    void liftingCostsRealEnergyAndNothingMovesWithoutTheShaft() {
        ShaftGrid grid = new ShaftGrid(5);
        GridPos motor = new GridPos(0, 0, 0);
        GridPos lift = new GridPos(1, 0, 0);
        grid.add(motor, NodeSpec.source(new TorqueSource(2000, 30, 1000, 0.3, 50_000), 0, 1).withInertia(20), EnumSet.of(Face.EAST));
        grid.add(lift, TransportPhysics.node(TransportPhysics.load(TransportKind.ELEVATOR, 16)), EnumSet.of(Face.WEST));
        grid.advance(0.05);
        assertEquals(0.0, TransportPhysics.speed(TransportKind.ELEVATOR, grid.state(lift).omega()), 0.0);
        grid.setInputPower(motor, 50_000);
        double height = 0;
        double work = 0;
        double friction = 0;
        for (int i = 0; i < 2000; i++) {
            grid.advance(0.05);
            double w = grid.state(lift).omega();
            height += TransportPhysics.speed(TransportKind.ELEVATOR, w) * 0.05;
            work -= grid.state(lift).powerWatts() * 0.05;
            friction += (0.5 + 0.01 * w) * w * 0.05;
        }
        assertTrue(height > 100);
        assertEquals(32 * 9.81 * height, work - friction, 1.0);
        assertTrue(TransportPhysics.load(TransportKind.CONVEYOR, 16).staticTorque() < TransportPhysics.load(TransportKind.ELEVATOR, 16).staticTorque());
        assertNull(TransportPhysics.load(TransportKind.CHUTE, 16));
        assertEquals(4.0, TransportPhysics.speed(TransportKind.CONVEYOR, -500), 0.0);
    }
}
