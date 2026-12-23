package com.mechanica.fluid.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.fluid.FluidPhase;
import com.mechanica.fluid.FluidProperties;
import com.mechanica.fluid.PumpSpec;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PipeGridTest {
    private static final double STEP = 0.2;
    private static final FluidProperties WATER = new FluidProperties(FluidPhase.LIQUID, 1000, 0, 0.001, 4186, 273.15, 373.15);
    private static final PumpSpec PUMP = new PumpSpec(3.5e6, 0.006, 0.8);

    /** Reservatorio aberto ou, com pressao, vaso fechado. */
    private static final class Tank implements PipePort {
        String held;
        int amount;
        final int capacity;
        final double pressure;

        Tank(String held, int amount, int capacity, double pressure) {
            this.held = held;
            this.amount = amount;
            this.capacity = capacity;
            this.pressure = pressure;
        }

        @Override
        public String fluid() {
            return amount > 0 ? held : null;
        }

        @Override
        public boolean accepts(String fluid) {
            return amount == 0 || fluid.equals(held);
        }

        @Override
        public int available() {
            return amount;
        }

        @Override
        public int room() {
            return capacity - amount;
        }

        @Override
        public int give(int wanted) {
            int out = Math.min(wanted, amount);
            amount -= out;
            return out;
        }

        @Override
        public int take(String fluid, int offered) {
            int in = Math.min(offered, room());
            held = fluid;
            amount += in;
            return in;
        }

        @Override
        public double pressurePa() {
            return pressure;
        }
    }

    private final PipeGrid grid = new PipeGrid(1000, f -> f.equals("gas") ? null : WATER);
    private final Map<GridPos, Tank> tanks = new HashMap<>();

    private static GridPos at(int x, int y) {
        return new GridPos(x, y, 0);
    }

    private Tank tank(GridPos pos, String fluid, int amount) {
        Tank t = new Tank(fluid, amount, 16_000, Double.NaN);
        tanks.put(pos, t);
        return t;
    }

    private void row(int from, int to, int y) {
        for (int x = from; x <= to; x++) {
            grid.add(at(x, y), PipePart.pipe(Set.of(Face.WEST, Face.EAST)));
        }
    }

    private void run(double seconds) {
        for (int i = 0; i < seconds / STEP; i++) {
            grid.advance(STEP, (part, side) -> tanks.get(part.relative(side)));
        }
    }

    /** Vasos comunicantes: o nivel se iguala, e nada se perde. */
    @Test
    void levelsEvenOut() {
        Tank a = tank(at(0, 0), "water", 10_000);
        Tank b = tank(at(6, 0), null, 0);
        row(1, 5, 0);
        run(120);
        assertEquals(10_000, a.amount + b.amount, 3);
        assertEquals(a.amount, b.amount, 60);
        assertEquals("water", b.held);
    }

    @Test
    void waterDoesNotClimbWithoutAPump() {
        Tank low = tank(at(0, 0), "water", 10_000);
        Tank high = tank(at(2, 3), null, 0);
        grid.add(at(1, 0), PipePart.pipe(Set.of(Face.WEST, Face.UP)));
        grid.add(at(1, 1), PipePart.pump(Face.UP, PUMP));
        grid.add(at(1, 2), PipePart.pipe(Set.of(Face.DOWN, Face.UP)));
        grid.add(at(1, 3), PipePart.pipe(Set.of(Face.DOWN, Face.EAST)));
        run(20);
        assertEquals(0, high.amount);
        grid.setControl(at(1, 1), 1.0);
        run(20);
        assertTrue(high.amount > 1500, "" + high.amount);
        assertEquals(10_000, low.amount + high.amount, 3);
        assertTrue(grid.pumpWatts(at(1, 1)) > 100.0);
        assertTrue(grid.flow(at(1, 0)) > 0.0);
    }

    /** A bomba so vence a caldeira se girar depressa o bastante: a pressao cai com o quadrado da rotacao. */
    @Test
    void pumpNeedsSpeedToBeatThePressure() {
        tank(at(0, 0), "water", 10_000);
        Tank boiler = new Tank("water", 0, 1000, 2.5e6);
        tanks.put(at(3, 0), boiler);
        grid.add(at(1, 0), PipePart.pump(Face.EAST, PUMP));
        row(2, 2, 0);
        grid.setControl(at(1, 0), 0.7); // 0,49 x 35 bar
        run(10);
        assertEquals(0, boiler.amount);
        grid.setControl(at(1, 0), 1.0);
        run(30);
        assertEquals(1000, boiler.amount);
    }

    /** A agua do condensador, em vacuo, volta para a caldeira; sem bomba, nada sai dele. */
    @Test
    void condensateReturnsFromVacuum() {
        Tank condenser = new Tank("water", 800, 5000, 5.0e3);
        Tank boiler = new Tank("water", 0, 1000, 2.5e6);
        tanks.put(at(0, 0), condenser);
        tanks.put(at(4, 0), boiler);
        row(1, 1, 0);
        grid.add(at(2, 0), PipePart.pump(Face.EAST, PUMP));
        row(3, 3, 0);
        run(10);
        assertEquals(800, condenser.amount);
        grid.setControl(at(2, 0), 1.0);
        run(60);
        assertEquals(800, boiler.amount + condenser.amount, 2);
        assertTrue(boiler.amount > 700, "" + boiler.amount);
    }

    @Test
    void valveSlowsAndStops() {
        Tank a = tank(at(0, 0), "water", 16_000);
        Tank b = tank(at(4, 0), null, 0);
        row(1, 1, 0);
        grid.add(at(2, 0), PipePart.valve(Face.EAST));
        row(3, 3, 0);
        grid.setControl(at(2, 0), 0.0);
        run(5);
        assertEquals(0, b.amount);
        grid.setControl(at(2, 0), 0.1);
        run(2);
        int throttled = b.amount;
        assertTrue(throttled > 0);
        grid.setControl(at(2, 0), 1.0);
        run(2);
        assertTrue(b.amount - throttled > 3 * throttled, throttled + " e depois " + b.amount);
        assertEquals(16_000, a.amount + b.amount, 3);
    }

    /** Dois fluidos no mesmo cano nao se misturam: um espera o outro acabar. */
    @Test
    void fluidsNeverMix() {
        Tank water = tank(at(0, 1), "water", 500);
        Tank lava = tank(at(1, 2), "lava", 500);
        Tank low = tank(at(3, 0), null, 0);
        grid.add(at(1, 1), PipePart.pipe(Set.of(Face.WEST, Face.UP, Face.EAST)));
        grid.add(at(2, 1), PipePart.pipe(Set.of(Face.WEST, Face.DOWN)));
        grid.add(at(2, 0), PipePart.pipe(Set.of(Face.UP, Face.EAST)));
        run(60);
        assertEquals(500, low.amount, 3);
        assertTrue(water.amount == 500 || lava.amount == 500);
    }

    /** Varios destinos, um anel e uma ponta cega: a conta fecha, e a rede desligada nao mexe em nada. */
    @Test
    void branchesAndLoopsConserveFluid() {
        Tank top = tank(at(0, 5), "water", 9000);
        grid.add(at(0, 4), PipePart.pipe(Set.of(Face.UP, Face.DOWN)));
        grid.add(at(0, 3), PipePart.pipe(Set.of(Face.UP, Face.EAST, Face.WEST, Face.DOWN)));
        grid.add(at(1, 3), PipePart.pipe(Set.of(Face.WEST, Face.DOWN)));
        grid.add(at(1, 2), PipePart.pipe(Set.of(Face.UP, Face.WEST, Face.EAST)));
        grid.add(at(0, 2), PipePart.pipe(Set.of(Face.UP, Face.EAST, Face.DOWN)));
        Tank left = tank(at(0, 1), null, 0);
        Tank right = tank(at(2, 2), null, 0);
        run(60);
        assertEquals(9000, top.amount + left.amount + right.amount, 5);
        assertTrue(top.amount < 100, "" + top.amount);
        assertTrue(left.amount > 1000);
        int before = left.amount;
        grid.remove(at(0, 3));
        top.amount = 5000;
        run(5);
        assertEquals(before, left.amount, 2500);
        assertEquals(5000, top.amount);
    }

    @Test
    void uselessPipesCostNothing() {
        row(0, 5, 0);
        run(1);
        assertNull(grid.fluid(at(0, 0)));
        tank(at(-1, 0), "gas", 100);
        tank(at(6, 0), null, 0);
        run(1);
        assertNull(grid.fluid(at(0, 0)));
    }
}
