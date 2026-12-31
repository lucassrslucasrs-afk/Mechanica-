package com.mechanica.industrial.electric;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.network.Axis;
import com.mechanica.api.network.Face;
import com.mechanica.industrial.combustion.CapacityClass;
import com.mechanica.industrial.electric.MotorLayout.Problem;
import com.mechanica.structures.selection.GridPos;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Motores eletricos montados: o que vale, quanto entregam e quando desarmam. */
class MotorLayoutTest {
    private static final GridPos CONTROLLER = new GridPos(0, 0, 0);

    /** Rotor em x de 1 a n, um estator em cima de cada bloco com duas bobinas, carcaca, mancal e partida. */
    private static Map<GridPos, MotorPart> motor(int n) {
        Map<GridPos, MotorPart> m = new HashMap<>();
        for (int x = 1; x <= n; x++) {
            m.put(new GridPos(x, 0, 0), MotorPart.ROTOR);
            m.put(new GridPos(x, 1, 0), MotorPart.STATOR);
            m.put(new GridPos(x, 2, 0), MotorPart.COIL);
            m.put(new GridPos(x, 1, 1), MotorPart.COIL);
        }
        m.put(new GridPos(1, 1, -1), MotorPart.CASING);
        m.put(new GridPos(1, -1, 0), MotorPart.BEARING);
        m.put(new GridPos(2, -1, 0), MotorPart.STARTER);
        return m;
    }

    private static MotorLayout check(Map<GridPos, MotorPart> m) {
        return MotorLayout.check(CONTROLLER, m, Set.of(), 0);
    }

    private static boolean has(MotorLayout l, Problem.Kind kind, MotorPart part) {
        return l.problems().stream().anyMatch(p -> p.kind() == kind && p.part() == part);
    }

    @Test
    void recognisesAnInductionMotorAndItsPower() {
        MotorLayout l = check(motor(3));
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(Axis.X, l.axis());
        assertEquals(Face.EAST, l.coupling());
        assertEquals(3, l.stators());
        assertEquals(6, l.coils());
        assertEquals(MotorKind.INDUCTION, l.kind());
        assertEquals(36_000.0, MotorPerformance.ratedWatts(l), 1e-6); // 6 bobinas de 6 kW, o rotor aguenta mais
        assertEquals(36_000.0 / 0.85, MotorPerformance.inputWatts(l, 1.0), 1e-6);
        assertEquals(1800.0, MotorPerformance.rpm(l, 0.3), 1e-9); // sem inversor o giro nao muda
        assertEquals(36_000.0, MotorPerformance.rotorTorque(l) * 1800.0 * 2 * Math.PI / 60.0, 1e-6); // P = T x omega
    }

    @Test
    void inverterSetsTheSpeedAndExciterMakesItSynchronous() {
        Map<GridPos, MotorPart> m = motor(3);
        m.put(new GridPos(3, -1, 0), MotorPart.INVERTER);
        m.put(new GridPos(1, 0, 1), MotorPart.EXCITER);
        MotorLayout l = check(m);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(MotorKind.SYNCHRONOUS, l.kind());
        assertEquals(0.94, MotorPerformance.efficiency(l), 1e-9);
        assertEquals(900.0, MotorPerformance.rpm(l, 0.5), 1e-9);
        assertEquals(18_000.0, MotorPerformance.watts(l, 0.5), 1e-6); // torque igual, metade do giro, metade da potencia
        assertEquals(450.0, MotorPerformance.rpm(l, 0.1), 1e-9); // nunca abaixo de 25%
    }

    @Test
    void theRotorLimitsCoilsAndExtraCoilsAreLoose() {
        Map<GridPos, MotorPart> m = motor(1);
        m.put(new GridPos(1, 0, -1), MotorPart.STATOR); // segundo estator, do outro lado
        m.put(new GridPos(1, 0, -2), MotorPart.COIL);
        m.put(new GridPos(2, 0, -1), MotorPart.COIL);
        m.put(new GridPos(1, -1, -1), MotorPart.COIL); // terceira no segundo estator: nao vale
        MotorLayout l = check(m);
        assertTrue(has(l, Problem.Kind.LOOSE_COIL, MotorPart.COIL));
        m.remove(new GridPos(1, -1, -1));
        l = check(m);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(4, l.coils());
        assertEquals(Math.min(24_000.0, 120.0 * 1800.0 * 2 * Math.PI / 60.0), MotorPerformance.ratedWatts(l), 1e-6); // um bloco de rotor: 22,6 kW
    }

    @Test
    void bigMotorsNeedAStarterAndCasings() {
        Map<GridPos, MotorPart> m = motor(6);
        m.remove(new GridPos(2, -1, 0));
        MotorLayout l = check(m);
        assertTrue(has(l, Problem.Kind.MISSING, MotorPart.STARTER));
        assertTrue(has(l, Problem.Kind.MISSING, MotorPart.CASING)); // 6 estatores, 1 carcaca: falta 1
        Map<GridPos, MotorPart> small = motor(2);
        small.remove(new GridPos(2, -1, 0));
        assertTrue(check(small).valid(), "24 kW nao precisa de partida suave");
    }

    @Test
    void outputsMustSitOnTheFarEndOfTheRotor() {
        Map<GridPos, MotorPart> m = motor(3);
        MotorLayout l = MotorLayout.check(CONTROLLER, m, Set.of(new GridPos(4, 0, 0)), 0);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(Map.of(new GridPos(4, 0, 0), Face.EAST), l.outputs());
        assertEquals(2, MotorPerformance.shares(l));
        assertEquals(MotorPerformance.inputWatts(l, 1.0) / 2, MotorPerformance.torque(l, 1.0, 2).ratedInputPower(), 1e-6);
        MotorLayout side = MotorLayout.check(CONTROLLER, m, Set.of(new GridPos(2, 0, 1)), 0);
        assertTrue(side.problems().stream().anyMatch(p -> p.kind() == Problem.Kind.LOOSE_OUTPUT));
    }

    @Test
    void invalidShapes() {
        Map<GridPos, MotorPart> bent = motor(3);
        bent.put(new GridPos(3, 0, 1), MotorPart.ROTOR);
        assertTrue(has(check(bent), Problem.Kind.ROTOR_NOT_STRAIGHT, MotorPart.ROTOR));
        Map<GridPos, MotorPart> noBearing = motor(2);
        noBearing.remove(new GridPos(1, -1, 0));
        assertTrue(has(check(noBearing), Problem.Kind.MISSING, MotorPart.BEARING));
        Map<GridPos, MotorPart> floating = motor(2);
        floating.put(new GridPos(1, 3, 0), MotorPart.STATOR);
        assertTrue(has(check(floating), Problem.Kind.LOOSE_STATOR, MotorPart.STATOR));
        Map<GridPos, MotorPart> far = motor(2);
        far.keySet().removeIf(p -> p.x() == 1 && p.y() == 0);
        assertFalse(check(far).valid());
    }

    @Test
    void scanSkipsOutputsAndOtherControllers() {
        Map<GridPos, MotorPart> m = motor(2);
        GridPos output = new GridPos(3, 0, 0);
        GridPos beyond = new GridPos(4, 0, 0);
        Optional<MotorLayout> l = MotorLayout.scan(CONTROLLER, p -> p.equals(output) ? Optional.of(MotorLayout.Cell.OUTPUT)
                : p.equals(beyond) ? Optional.of(MotorLayout.Cell.of(MotorPart.STATOR)) : Optional.ofNullable(m.get(p)).map(MotorLayout.Cell::of));
        assertTrue(l.get().valid(), l.get().problems().toString()); // o estator depois da saida nao entra
        assertEquals(1, l.get().outputs().size());
        assertTrue(MotorLayout.scan(CONTROLLER, p -> p.x() == 2 ? null : Optional.ofNullable(m.get(p)).map(MotorLayout.Cell::of)).isEmpty());
    }

    @Test
    void driveRampsTripsOnOverloadAndOverheat() {
        MotorLayout l = check(motor(3));
        MotorDrive drive = new MotorDrive();
        drive.update(l, 1.0, true, 0.0, 120.0, 4, 0.05);
        assertTrue(drive.demand() < MotorPerformance.inputWatts(l, 1.0) * 0.05, "partida suave sobe devagar");
        for (int i = 0; i < 100; i++) {
            drive.update(l, 1.0, true, 0.0, 120.0, 4, 0.05);
        }
        assertEquals(Math.min(MotorPerformance.inputWatts(l, 1.0), MotorDrive.cableLimit(120.0, 4)), drive.demand(), 1e-6);
        for (int i = 0; i < 200 && drive.trip() == MotorDrive.Trip.NONE; i++) {
            drive.update(l, 1.0, true, 0.0, 120.0, 4, 0.05); // eixo travado
        }
        assertEquals(MotorDrive.Trip.OVERLOAD, drive.trip());
        assertEquals(0.0, drive.demand());
        // sem ventilador e com o motor grande, as bobinas passam do limite
        MotorDrive hot = new MotorDrive();
        for (int i = 0; i < 200_000 && hot.trip() == MotorDrive.Trip.NONE; i++) {
            hot.heat(l, MotorPerformance.inputWatts(l, 1.0), 1.0);
        }
        assertEquals(MotorPerformance.fansShort(l) > 0 ? MotorDrive.Trip.OVERHEAT : MotorDrive.Trip.NONE, hot.trip());
        Map<GridPos, MotorPart> cooled = motor(3);
        for (int i = 0; i < MotorPerformance.fansShort(l); i++) {
            cooled.put(new GridPos(1 + i, 3, 0), MotorPart.FAN);
        }
        assertEquals(0, MotorPerformance.fansShort(check(cooled)));
    }

    @Test
    void synchronousLosesStepQuickly() {
        Map<GridPos, MotorPart> m = motor(3);
        m.put(new GridPos(1, 0, 1), MotorPart.EXCITER);
        MotorLayout l = check(m);
        MotorDrive drive = new MotorDrive();
        int ticks = 0;
        while (drive.trip() == MotorDrive.Trip.NONE && ticks < 400) {
            drive.update(l, 1.0, true, 10.0, 120.0, 4, 0.05);
            ticks++;
        }
        assertEquals(MotorDrive.Trip.PULLOUT, drive.trip());
        assertTrue(ticks < 100, "perde o passo em poucos segundos: " + ticks);
    }

    @Test
    void capacityGrowsWithTheMotor() {
        assertEquals(CapacityClass.M1, MotorPerformance.capacity(check(motor(2))));
        Map<GridPos, MotorPart> big = motor(12);
        big.put(new GridPos(5, 1, -1), MotorPart.CASING);
        big.put(new GridPos(9, 1, -1), MotorPart.CASING);
        MotorLayout l = check(big);
        assertTrue(l.valid(), l.problems().toString());
        assertEquals(144_000.0, MotorPerformance.ratedWatts(l), 1e-6);
        assertEquals(CapacityClass.M2, MotorPerformance.capacity(l));
    }
}
