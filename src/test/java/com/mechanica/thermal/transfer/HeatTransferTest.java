package com.mechanica.thermal.transfer;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.materials.PhysicalProperties;
import com.mechanica.thermal.ThermalSpec;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Leis isoladas: conducao, conveccao, radiacao, isolamento e refrigerante. */
class HeatTransferTest {
    static final PhysicalProperties COPPER = new PhysicalProperties(8960, 3, 220, 400, 5.96e7, 385, 600, 0.35);
    static final PhysicalProperties IRON = new PhysicalProperties(7870, 4, 350, 80, 1e7, 449, 800, 0.5);
    static final PhysicalProperties WOOD = new PhysicalProperties(700, 2, 90, 0.17, 1e-13, 1700, 450, 0.15);
    private static final double AMB = 300.0;

    @Test
    void conductionFollowsFourierAndTheMaterial() {
        assertEquals(80.0 * 1.0 / 0.5, HeatTransferMath.conduction(80, 1.0, 0.5), 1e-12);
        double copper = HeatTransferMath.betweenBodies(COPPER, 0.5, COPPER, 0.5, 1.0);
        double iron = HeatTransferMath.betweenBodies(IRON, 0.5, IRON, 0.5, 1.0);
        double wood = HeatTransferMath.betweenBodies(WOOD, 0.5, WOOD, 0.5, 1.0);
        assertEquals(400.0, copper, 1e-9); // dois meios blocos = um bloco inteiro: kA/L
        assertEquals(80.0, iron, 1e-9);
        assertEquals(0.17, wood, 1e-12);
        // em serie o pior condutor domina
        double mixed = HeatTransferMath.betweenBodies(COPPER, 0.5, WOOD, 0.5, 1.0);
        assertTrue(mixed < 2 * wood && mixed > wood);
        assertEquals(0.0, HeatTransferMath.series(5.0, 0.0), 0.0);
        assertEquals(5.0, HeatTransferMath.series(5.0, Double.POSITIVE_INFINITY), 1e-12);
    }

    @Test
    void radiationMatchesStefanBoltzmannAndVanishesInEquilibrium() {
        // corpo negro de 1 m² a 1000 K para o zero quase absoluto: sigma T^4 = 56 703,74 W
        assertEquals(56703.74419, HeatTransferMath.radiation(1.0, 1.0, 1000.0, 1e-6), 1e-4);
        assertEquals(0.0, HeatTransferMath.radiation(0.9, 2.0, AMB, AMB), 0.0);
        assertEquals(-HeatTransferMath.radiation(0.9, 2.0, 500, 300), HeatTransferMath.radiation(0.9, 2.0, 300, 500), 1e-9);
    }

    @Test
    void convectionModesAreOrderedAndFinishMatters() {
        double last = -1.0;
        for (ConvectionMode m : ConvectionMode.values()) {
            double loss = SurfaceExchange.of(1.0, m, SurfaceFinish.NON_RADIATING).heatLoss(400, AMB);
            assertEquals(m.coefficientWPerM2K() * 100.0, loss, 1e-9);
            assertTrue(loss > last);
            last = loss;
        }
        double polished = SurfaceExchange.of(1, ConvectionMode.STILL_AIR, SurfaceFinish.POLISHED_METAL).heatLoss(900, AMB);
        double oxidized = SurfaceExchange.of(1, ConvectionMode.STILL_AIR, SurfaceFinish.OXIDIZED_METAL).heatLoss(900, AMB);
        assertTrue(oxidized > 2.0 * polished);
    }

    @Test
    void insulationReducesLossAndTheOuterFaceBalances() {
        SurfaceExchange bare = SurfaceExchange.of(6.0, ConvectionMode.STILL_AIR, SurfaceFinish.MATTE);
        SurfaceExchange thin = bare.insulated(6.0, List.of(InsulationLayer.of(WOOD, 0.05)));
        SurfaceExchange thick = bare.insulated(6.0, List.of(InsulationLayer.of(WOOD, 0.05), InsulationLayer.of(WOOD, 0.15)));
        double t = 800.0;
        assertTrue(thin.heatLoss(t, AMB) < 0.5 * bare.heatLoss(t, AMB));
        assertTrue(thick.heatLoss(t, AMB) < 0.5 * thin.heatLoss(t, AMB));
        // o que atravessa o isolamento e o que sai da face externa
        double outer = thin.outerSurface(t, AMB);
        assertTrue(outer > AMB && outer < t);
        assertEquals(thin.insulationWPerK() * (t - outer), thin.heatLoss(t, AMB), 1e-6);
        // ambiente mais quente: o calor entra e a face externa fica entre os dois
        assertTrue(thin.heatLoss(300, 900) < 0.0);
        double hotOuter = thin.outerSurface(300, 900);
        assertTrue(hotOuter > 300 && hotOuter < 900);
        assertEquals(thin.insulationWPerK() * (300 - hotOuter), thin.heatLoss(300, 900), 1e-6);
        // caso linear: serie
        SurfaceExchange linear = SurfaceExchange.linear(new ThermalSpec(1, 10)).insulated(1.0, List.of(new InsulationLayer(1.0, 0.1)));
        assertEquals(5.0 * 100.0, linear.heatLoss(400, AMB), 1e-9);
        assertEquals(350.0, linear.outerSurface(400, AMB), 1e-9);
        assertEquals(bare, thin.insulated(6.0, List.of())); // retirar o isolamento volta ao original
    }

    @Test
    void slopeIsTheDerivativeOfTheLoss() {
        SurfaceExchange bare = SurfaceExchange.of(2.0, ConvectionMode.FORCED_AIR, SurfaceFinish.OXIDIZED_METAL);
        SurfaceExchange wrapped = bare.insulated(2.0, List.of(new InsulationLayer(0.5, 0.05)));
        for (SurfaceExchange x : List.of(bare, wrapped)) {
            for (double t : new double[] {250, 400, 1200}) {
                double numeric = (x.heatLoss(t + 0.01, AMB) - x.heatLoss(t - 0.01, AMB)) / 0.02;
                assertEquals(numeric, x.heatLossSlope(t, AMB), 1e-5 * numeric);
            }
        }
    }

    @Test
    void coolantIsLimitedByFlowAndByContact() {
        double cp = 4186.0;
        assertEquals(0.0, HeatTransferMath.coolantStream(0.0, cp, 500), 0.0);
        assertEquals(0.01 * cp, HeatTransferMath.coolantStream(0.01, cp, 1e6), 1e-6); // pouca agua: sai na temperatura do corpo
        assertEquals(500.0, HeatTransferMath.coolantStream(1e6, cp, 500), 1e-3); // agua de sobra: limitado pelo contato
        double last = 0.0;
        for (double m = 0.01; m < 10; m *= 2) {
            double g = HeatTransferMath.coolantStream(m, cp, 500);
            assertTrue(g > last && g < Math.min(m * cp, 500.0));
            last = g;
        }
    }

    @Test
    void biotTellsWhenOneTemperatureIsNotEnough() {
        double iron = HeatTransferMath.biot(10, 1.0, 6.0, 80);
        double wood = HeatTransferMath.biot(10, 1.0, 6.0, 0.17);
        assertTrue(iron < HeatTransferMath.LUMPED_BIOT_LIMIT);
        assertTrue(wood > HeatTransferMath.LUMPED_BIOT_LIMIT);
    }

    @Test
    void rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> HeatTransferMath.conduction(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> HeatTransferMath.conduction(1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> HeatTransferMath.series());
        assertThrows(IllegalArgumentException.class, () -> HeatTransferMath.series(1, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new InsulationLayer(0, 0.1));
        assertThrows(IllegalArgumentException.class, () -> new SurfaceExchange(-1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new SurfaceExchange(1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> HeatTransferMath.coolantStream(1, 0, 1));
    }
}
