package com.mechanica.structures.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.structures.selection.GridPos;
import com.mechanica.structures.vehicle.VehicleBuilder.Advice;
import com.mechanica.structures.vehicle.VehicleBuilderTest.Craft;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A ficha da oficina precisa dizer o que o veiculo faz de verdade. */
class VehicleSheetTest {
    private static Craft car(double load, boolean driven) {
        Craft c = new Craft();
        c.put(VehicleBlock.of(VehicleBlock.Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).frame(0, 1, 1).plain(load, 0, 1, 2).rod(0, 1, 0);
        if (driven) {
            c.engine(0, 1, 3);
        } else {
            c.frame(0, 1, 3);
        }
        for (int x : new int[] {-1, 1}) {
            c.wheel(x, 1, 0).wheel(x, 1, 3);
        }
        return c.ready(new GridPos(0, 2, 1), 0);
    }

    private static VehicleSheet sheet(Craft c) {
        return VehicleSheet.of(c.vehicle, c.mass, c.drag, VehicleBuilder.problems(c.vehicle, c.mass, c.drag, Advice.NONE));
    }

    @Test
    void theTopSpeedIsWhatItReallyReaches() {
        Craft c = car(400, true);
        VehicleSheet s = sheet(c);
        assertEquals(c.mass.massKg(), s.massKg());
        assertEquals(2, s.driven());
        assertEquals(4, s.wheels());
        assertEquals(1.4, s.roadGrip(), 1.0e-9);
        assertTrue(s.wheelTorque() > 0.0 && s.watts() > s.neededWatts() && s.neededWatts() > 0.0);
        c.run(0, 0, 0, 2);
        c.run(1, 0, 0, 60);
        assertEquals(1.0, Math.abs(c.speed()) / s.topSpeed(), 0.12, s.topSpeed() + " m/s na ficha e " + c.speed());
    }

    /** Carro com motor montado por pecas, como o do jogador: diesel de 2 cilindros (40 kW) e de gasolina de 4 (64 kW). */
    private static Craft builtCar(double watts, double kg) {
        Craft c = new Craft();
        c.put(VehicleBlock.of(VehicleBlock.Kind.COCKPIT), 40, 0, 2, 0).plain(15, 0, 2, 1).frame(0, 1, 1).plain(kg, 0, 1, 2).rod(0, 1, 0);
        c.engine(0, 1, 3);
        c.blocks.put(new GridPos(0, 1, 3), VehicleBlock.engine(EngineSize.built(EngineSize.Built.COMBUSTION, watts, kg, 0.36, 800.0)));
        for (int x : new int[] {-1, 1}) {
            c.wheel(x, 1, 0).wheel(x, 1, 3);
        }
        return c.ready(new GridPos(0, 2, 1), 0);
    }

    @Test
    void aBuiltEngineDrivesTheCar() {
        for (double watts : new double[] {40_000.0, 64_000.0}) {
            Craft c = builtCar(watts, 1400.0); // pecas de motor pesam: o carro do jogo fica perto de 1,7 t
            c.run(0, 0, 0, 2);
            c.run(1, 0, 0, 20);
            assertTrue(Math.abs(c.speed()) > 5.0, watts / 1000 + " kW: so " + c.speed() + " m/s, ficha " + sheet(c).topSpeed());
        }
    }

    @Test
    void theSpareLoadIsWhatIsLeftBeforeTheLimit() {
        double spare = sheet(car(400, true)).spareKg();
        assertTrue(spare > 1000.0, "" + spare);
        VehicleSheet over = sheet(car(400 + 12 * spare, true));
        assertTrue(over.spareKg() < 0.0);
        assertTrue(over.problems().contains(Advice.WEAK_TIRES), "" + over.problems());
    }

    @Test
    void allTheProblemsComeAtOnce() {
        Craft c = car(80_000, false);
        VehicleSheet s = sheet(c);
        assertTrue(s.problems().containsAll(List.of(Advice.NO_DRIVE, Advice.WEAK_TIRES)), "" + s.problems());
        assertEquals(0.0, s.topSpeed());
        assertEquals(0, s.driven());
        assertFalse(s.problems().contains(Advice.NONE));
    }
}
