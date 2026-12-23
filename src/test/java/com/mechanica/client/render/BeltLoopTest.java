package com.mechanica.client.render;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.mechanical.grid.BeltKind;
import com.mechanica.mechanical.grid.Cog;
import java.util.List;
import org.junit.jupiter.api.Test;

class BeltLoopTest {
    private static final double RADIUS = 0.4;

    /** Cada trecho mede o que diz medir: assim a textura nao estica. */
    @Test
    void lengthsMatchTheDrawing() {
        List<BeltLoop.Point> loop = BeltLoop.around(3.0, -2.0, RADIUS);
        for (int i = 1; i < loop.size(); i++) {
            BeltLoop.Point a = loop.get(i - 1);
            BeltLoop.Point b = loop.get(i);
            double drawn = Math.hypot(b.x() + RADIUS * b.normalX() - a.x() - RADIUS * a.normalX(), b.y() + RADIUS * b.normalY() - a.y() - RADIUS * a.normalY());
            assertEquals(b.along() - a.along(), drawn, 1.0e-9, "trecho " + i);
        }
    }

    /** Os retos sao tangentes, e o contorno passa por fora das polias, sem cruzar no meio. */
    @Test
    void wrapsTheFarSideOfEachPulley() {
        List<BeltLoop.Point> loop = BeltLoop.around(5.0, 0.0, RADIUS);
        assertTrue(loop.stream().anyMatch(p -> p.x() == 0.0 && p.normalX() < -0.99));
        assertTrue(loop.stream().anyMatch(p -> p.x() == 5.0 && p.normalX() > 0.99));
        assertTrue(loop.stream().noneMatch(p -> p.x() == 0.0 && p.normalX() > 1.0e-9));
    }

    @Test
    void reachAndCost() {
        assertEquals(BeltKind.Problem.NONE, BeltKind.BELT.check(true, 0, 8));
        assertEquals(BeltKind.Problem.TOO_FAR, BeltKind.CHAIN.check(true, 0, 4.1));
        assertEquals(BeltKind.Problem.NOT_ALIGNED, BeltKind.BELT.check(true, 1, 3));
        assertEquals(BeltKind.Problem.NOT_ALIGNED, BeltKind.BELT.check(false, 0, 3));
        assertEquals(1, BeltKind.BELT.cost(7.3));
        assertEquals(4, BeltKind.CHAIN.cost(3.2));
    }

    /** Dente no vao: na linha entre os centros, uma mostra meio dente a mais que a outra. */
    @Test
    void teethMesh() {
        MovingPart small = MovingParts.of("cogwheel").get(1);
        MovingPart large = MovingParts.of("large_cogwheel").get(1);
        assertEquals(0.5, contact(small, false, 0) + contact(small, true, 0), 1.0e-9);
        for (boolean odd : new boolean[] {false, true}) {
            double sum = contact(small, odd, 45) + contact(large, odd, 45);
            assertEquals(0.5, sum - Math.floor(sum), 1.0e-9);
        }
    }

    /** Fracao de dente que aponta para esta direcao (graus). */
    private static double contact(MovingPart part, boolean odd, double degrees) {
        double pitch = 360.0 / part.teeth().teeth();
        double turns = (degrees - Math.toDegrees(part.toothOffset(odd))) / pitch;
        return turns - Math.floor(turns);
    }

    @Test
    void toothCountsAreTheOnesDrawn() {
        assertEquals(8, Cog.Size.SMALL.teeth());
        assertEquals(16, Cog.Size.LARGE.teeth());
    }
}
