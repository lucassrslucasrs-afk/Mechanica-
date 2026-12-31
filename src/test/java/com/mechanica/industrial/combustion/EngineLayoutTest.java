package com.mechanica.industrial.combustion;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.combustion.EngineLayout.Configuration;
import com.mechanica.industrial.combustion.EngineLayout.Problem;
import com.mechanica.structures.selection.GridPos;
import com.mechanica.thermal.combustion.FuelKind;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Motores montados bloco a bloco: o jogo reconhece qualquer formato, mas so funciona o que esta completo. */
class EngineLayoutTest {
    private static final GridPos CONTROLLER = new GridPos(0, 0, 0);

    /** Virabrequim em x de 1 a {@code throws}, com o controlador na ponta (x = 0). */
    private static Map<GridPos, EnginePart> crank(int throwsCount) {
        Map<GridPos, EnginePart> m = new HashMap<>();
        for (int x = 1; x <= throwsCount; x++) {
            m.put(new GridPos(x, 0, 0), EnginePart.CRANKSHAFT);
        }
        return m;
    }

    /** Uma fileira de cilindros para o lado {@code side}, cabecotes, admissao e escape encostados nos cabecotes. */
    private static void bank(Map<GridPos, EnginePart> m, int throwsCount, Face side, EnginePart head) {
        for (int x = 1; x <= throwsCount; x++) {
            GridPos c = new GridPos(x, 0, 0).relative(side);
            m.put(c, EnginePart.CYLINDER);
            m.put(c.relative(side), head);
        }
        // coletores do lado de fora dos cabecotes, um a cada quatro cilindros
        for (int x = 1; x <= throwsCount; x += EngineLayout.CYLINDERS_PER_MANIFOLD) {
            GridPos h = new GridPos(x, 0, 0).relative(side).relative(side);
            m.put(h.relative(side), EnginePart.INTAKE);
            GridPos e = new GridPos(Math.min(x + 1, throwsCount), 0, 0).relative(side).relative(side).relative(side);
            m.put(e.equals(h.relative(side)) ? h.relative(Face.WEST.axis() == side.axis() ? Face.UP : Face.WEST) : e, EnginePart.EXHAUST);
        }
    }

    private static Map<GridPos, EnginePart> extras(Map<GridPos, EnginePart> m) {
        m.put(new GridPos(1, 0, 0).relative(Face.SOUTH).relative(Face.SOUTH).relative(Face.SOUTH).relative(Face.SOUTH), EnginePart.COOLER);
        m.put(new GridPos(0, -1, 0), EnginePart.FUEL_TANK); // embaixo do controlador
        m.put(new GridPos(1, -1, 0), EnginePart.STARTER); // embaixo do virabrequim
        return m;
    }

    private static EngineLayout check(Map<GridPos, EnginePart> m) {
        return EngineLayout.check(CONTROLLER, m, 0);
    }

    @Test
    void dieselVEightIsRecognisedWithItsRealNumbers() {
        Map<GridPos, EnginePart> m = crank(4);
        bank(m, 4, Face.UP, EnginePart.DIESEL_HEAD);
        bank(m, 4, Face.NORTH, EnginePart.DIESEL_HEAD);
        EngineLayout l = check(extras(m));
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(8, l.cylinders());
        assertEquals(Configuration.V, l.configuration());
        assertEquals(Ignition.DIESEL, l.ignition());
        assertEquals(Axis.X, l.axis());
        assertEquals(Face.EAST, l.coupling());
        // P = T x omega no virabrequim
        double p = EnginePerformance.watts(l);
        // oito cilindros diesel dao 160 kW, mas dois por bloco passam do torque do virabrequim de 4 blocos
        assertEquals(Math.min(8 * 20_000.0, 4 * EnginePerformance.THROW_TORQUE * 1800 * 2 * Math.PI / 60), p, 1e-6);
        assertEquals(p, EnginePerformance.crankTorque(l) * 1800.0 * 2 * Math.PI / 60.0, 1e-6);
        assertEquals(CapacityClass.M2, EnginePerformance.capacity(l));
        assertEquals(1.0, EnginePerformance.vibration(l), 1e-9);
        double kgPerHour = EnginePerformance.fuelKgPerHour(l, FuelKind.DIESEL);
        assertEquals(p / 0.36 / 45e6 * 3600, kgPerHour, 1e-9);
    }

    @Test
    void theSameBlocksMakeDifferentEnginesByHowTheyAreLaidOut() {
        Map<GridPos, EnginePart> inline = crank(4);
        bank(inline, 4, Face.UP, EnginePart.SPARK_HEAD);
        assertEquals(Configuration.INLINE_VERTICAL, check(extras(inline)).configuration());
        Map<GridPos, EnginePart> lying = crank(4);
        bank(lying, 4, Face.NORTH, EnginePart.SPARK_HEAD);
        assertEquals(Configuration.INLINE_HORIZONTAL, check(extras(lying)).configuration());
        Map<GridPos, EnginePart> boxer = crank(2);
        bank(boxer, 2, Face.NORTH, EnginePart.SPARK_HEAD);
        bank(boxer, 2, Face.SOUTH, EnginePart.SPARK_HEAD);
        EngineLayout b = check(extras(boxer));
        assertEquals(Configuration.OPPOSED, b.configuration(), b.problems().toString());
        // o quatro em linha vibra mais que o contraposto de quatro
        assertTrue(EnginePerformance.vibration(check(extras(inline))) > EnginePerformance.vibration(b));
    }

    @Test
    void addingCylindersRaisesPowerFuelAndHeatUpToWhatTheCrankCarries() {
        double[] watts = new double[3];
        double[] rise = new double[3];
        int[] cyl = {2, 4, 6};
        for (int i = 0; i < 3; i++) {
            Map<GridPos, EnginePart> m = crank(cyl[i]);
            bank(m, cyl[i], Face.UP, EnginePart.SPARK_HEAD);
            EngineLayout l = check(extras(m));
            assertTrue(l.valid(), cyl[i] + " " + l.problems() + " " + m);
            watts[i] = EnginePerformance.watts(l);
            rise[i] = EnginePerformance.fullLoadRise(l);
        }
        assertTrue(watts[0] < watts[1] && watts[1] < watts[2]);
        assertTrue(rise[0] < rise[2], java.util.Arrays.toString(rise));
        // virabrequim curto: dois cilindros por bloco ate o limite de torque dele
        Map<GridPos, EnginePart> m = crank(1);
        bank(m, 1, Face.UP, EnginePart.DIESEL_HEAD);
        bank(m, 1, Face.NORTH, EnginePart.DIESEL_HEAD);
        EngineLayout l = check(extras(m));
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(EnginePerformance.THROW_TORQUE * 1800 * 2 * Math.PI / 60, EnginePerformance.watts(l), 1e-6, "o virabrequim limita");
    }

    @Test
    void coolersAreCountedAndMissingOnesAreReported() {
        Map<GridPos, EnginePart> m = crank(4);
        bank(m, 4, Face.UP, EnginePart.DIESEL_HEAD);
        bank(m, 4, Face.NORTH, EnginePart.DIESEL_HEAD);
        extras(m);
        m.values().removeIf(p -> p == EnginePart.COOLER);
        EngineLayout bare = check(m);
        assertTrue(bare.valid(), "sem arrefecedor ainda liga, mas esquenta");
        assertTrue(EnginePerformance.coolersShort(bare) > 0);
        assertTrue(EnginePerformance.fullLoadRise(bare) > 100.0);
        m.put(new GridPos(1, 0, -4), EnginePart.COOLER);
        m.put(new GridPos(2, 0, -4), EnginePart.COOLER);
        EngineLayout cooled = check(m);
        assertEquals(0, EnginePerformance.coolersShort(cooled));
        assertTrue(EnginePerformance.fullLoadRise(cooled) < 100.0);
    }

    @Test
    void incompleteOrImpossibleEnginesAreNotRecognisedAsWorking() {
        Map<GridPos, EnginePart> m = crank(3);
        bank(m, 3, Face.UP, EnginePart.SPARK_HEAD);
        extras(m);
        assertTrue(check(m).valid());
        // cilindro sem cabecote
        Map<GridPos, EnginePart> noHead = new HashMap<>(m);
        noHead.remove(new GridPos(2, 2, 0));
        assertHas(check(noHead), Problem.Kind.NO_HEAD);
        // virabrequim torto
        Map<GridPos, EnginePart> bent = new HashMap<>(m);
        bent.put(new GridPos(3, 0, 1), EnginePart.CRANKSHAFT);
        assertHas(check(bent), Problem.Kind.CRANK_NOT_STRAIGHT);
        // cabecotes misturados
        Map<GridPos, EnginePart> mixed = new HashMap<>(m);
        mixed.put(new GridPos(2, 2, 0), EnginePart.DIESEL_HEAD);
        assertHas(check(mixed), Problem.Kind.MIXED_HEADS);
        // sem partida, sem tanque, sem escape
        for (EnginePart gone : new EnginePart[] {EnginePart.STARTER, EnginePart.FUEL_TANK, EnginePart.EXHAUST}) {
            Map<GridPos, EnginePart> without = new HashMap<>(m);
            without.values().removeIf(p -> p == gone);
            EngineLayout l = check(without);
            assertTrue(l.problems().stream().anyMatch(p -> p.kind() == Problem.Kind.MISSING && p.part() == gone), gone + ": " + l.problems());
        }
        // controlador fora da ponta do virabrequim
        Map<GridPos, EnginePart> side = new HashMap<>(m);
        side.remove(new GridPos(1, 0, 0));
        side.put(new GridPos(4, 0, 0), EnginePart.CRANKSHAFT);
        assertHas(EngineLayout.check(new GridPos(0, 0, 0), side, 0), Problem.Kind.NO_COUPLING);
        // tres cilindros num bloco de virabrequim
        Map<GridPos, EnginePart> crowded = crank(1);
        bank(crowded, 1, Face.UP, EnginePart.SPARK_HEAD);
        bank(crowded, 1, Face.NORTH, EnginePart.SPARK_HEAD);
        bank(crowded, 1, Face.SOUTH, EnginePart.SPARK_HEAD);
        assertHas(check(extras(crowded)), Problem.Kind.CRANK_OVERLOADED);
        assertFalse(EngineLayout.empty().valid());
        assertThrows(IllegalArgumentException.class, () -> EnginePerformance.watts(check(noHead)));
    }

    @Test
    void theScanStopsAtAnotherControllerAndWaitsForUnloadedChunks() {
        Map<GridPos, EnginePart> m = crank(2);
        bank(m, 2, Face.UP, EnginePart.SPARK_HEAD);
        extras(m);
        Optional<EngineLayout> found = EngineLayout.scan(CONTROLLER, p -> Optional.ofNullable(m.get(p)).map(EngineLayout.Cell::new));
        assertTrue(found.isPresent() && found.get().valid(), found.toString());
        assertTrue(EngineLayout.scan(CONTROLLER, p -> p.x() > 1 ? null : Optional.ofNullable(m.get(p)).map(EngineLayout.Cell::new)).isEmpty());
        Optional<EngineLayout> two = EngineLayout.scan(CONTROLLER, p -> p.equals(new GridPos(3, 0, 0)) ? Optional.of(EngineLayout.Cell.CONTROLLER)
                : Optional.ofNullable(m.get(p)).map(EngineLayout.Cell::new));
        assertHas(two.orElseThrow(), Problem.Kind.SECOND_CONTROLLER);
    }

    @Test
    void capacityClassesFollowPowerAndSizeNotShape() {
        assertEquals(CapacityClass.M1, CapacityClass.of(30_000, 2));
        assertEquals(CapacityClass.M3, CapacityClass.of(250_000, 12));
        assertEquals(CapacityClass.M2, CapacityClass.of(250_000, 4), "potencia de M3 com poucos cilindros fica em M2");
        assertEquals(CapacityClass.M5, CapacityClass.of(2_000_000, 40));
    }

    private static void assertHas(EngineLayout l, Problem.Kind kind) {
        assertTrue(l.problems().stream().anyMatch(p -> p.kind() == kind), kind + " em " + l.problems());
    }
}
