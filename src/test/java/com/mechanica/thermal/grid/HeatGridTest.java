package com.mechanica.thermal.grid;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Face;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HeatGridTest {
    private static final double AMBIENT = 293.15;
    private static final HeatGrid.Cell PIPE = new HeatGrid.Cell(8_000, 3_000, 0.5);
    private static final HeatGrid.Cell SEALED = new HeatGrid.Cell(8_000, 3_000, 0);

    private static final class Body implements HeatPort {
        double kelvin = AMBIENT;
        boolean wants = true;

        @Override
        public double kelvin() {
            return kelvin;
        }

        @Override
        public double heatCapacity() {
            return 50_000;
        }

        @Override
        public boolean wantsHeat() {
            return wants;
        }

        @Override
        public void addHeat(double joules) {
            kelvin += joules / heatCapacity();
        }
    }

    private final HeatGrid grid = new HeatGrid(100);
    private final Map<GridPos, Body> bodies = new HashMap<>();

    private static GridPos at(int x) {
        return new GridPos(x, 0, 0);
    }

    private void run(double seconds) {
        for (int i = 0; i < seconds / 0.2; i++) {
            grid.advance(0.2, AMBIENT, (pos, side) -> bodies.get(pos.relative(side)));
        }
    }

    /** Aquecedor, tres condutores e uma maquina: sem perda para o ar, todo o calor aparece em algum lugar. */
    @Test
    void heatArrivesAndNothingIsLost() {
        for (int x = 0; x < 4; x++) {
            grid.add(at(x), SEALED, AMBIENT);
        }
        Body boiler = new Body();
        bodies.put(at(4), boiler);
        grid.setPower(at(0), 30_000);
        run(100);
        double held = (boiler.kelvin - AMBIENT) * boiler.heatCapacity();
        for (int x = 0; x < 4; x++) {
            held += (grid.kelvin(at(x)) - AMBIENT) * SEALED.capacityJPerK();
        }
        assertEquals(3.0e6, held, 1.0);
        assertTrue(boiler.kelvin > AMBIENT + 10.0, "" + boiler.kelvin);
        assertTrue(grid.kelvin(at(0)) > grid.kelvin(at(1)) && grid.kelvin(at(3)) > boiler.kelvin, grid.kelvin(at(0)) + " " + grid.kelvin(at(1)) + " " + grid.kelvin(at(3)) + " " + boiler.kelvin);
    }

    @Test
    void coolsDownToTheAirAndNoFurther() {
        grid.add(at(0), PIPE, 900);
        run(3.0e5);
        assertEquals(AMBIENT, grid.kelvin(at(0)), 0.1);
    }

    /** Quem esta satisfeito nao recebe, mas um corpo mais quente continua cedendo. */
    @Test
    void satisfiedBodiesTakeNoHeat() {
        Body body = new Body();
        body.wants = false;
        bodies.put(at(1), body);
        grid.add(at(0), SEALED, 600);
        run(10);
        assertEquals(AMBIENT, body.kelvin);
        body.kelvin = 900;
        run(10);
        assertTrue(body.kelvin < 900);
    }

    @Test
    void hugeStepsNeverOvershoot() {
        grid.add(at(0), SEALED, 1000);
        grid.add(new GridPos(0, 1, 0), SEALED, 300);
        grid.advance(1.0e6, AMBIENT, (pos, side) -> null);
        assertEquals(650, grid.kelvin(at(0)), 1.0e-6);
        assertEquals(650, grid.kelvin(at(0).relative(Face.UP)), 1.0e-6);
    }
}
