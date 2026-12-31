package com.mechanica.exoarmor.mechanics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Torque, rotacao, potencia, rendimento, calor, desgaste e volante dos atuadores. */
class ExoActuatorsTest {
    private static Map<ExoPiece, ExoCondition> worn() {
        Map<ExoPiece, ExoCondition> m = new EnumMap<>(ExoPiece.class);
        for (ExoPiece p : ExoPiece.values()) {
            m.put(p, ExoCondition.NEW);
        }
        return m;
    }

    private static final double AMBIENT = 293.15;

    @Test
    void powerIsTorqueTimesSpeed() {
        assertEquals(60.0 * 2 * Math.PI * 100 / 60, ExoActuators.power(60.0, 100.0), 1e-9);
        List<ExoActuators.Need> needs = ExoActuators.needs(4.3, 55.0, false, EnumSet.allOf(ExoPiece.class));
        double legs = 55.0 * 9.81 * 4.3 * 0.15;
        assertEquals(legs, needs.stream().mapToDouble(ExoActuators.Need::watts).sum(), 1e-9);
        ExoActuators.Need knee = needs.stream().filter(n -> n.joint() == ExoJoint.KNEE).findFirst().orElseThrow();
        assertEquals(20.0 * 4.3, knee.rpm(), 1e-9);
        assertEquals(knee.watts(), ExoActuators.power(knee.torque(), knee.rpm()), 1e-9); // P = T 2π RPM / 60
        assertTrue(ExoActuators.needs(0.0, 55.0, false, EnumSet.allOf(ExoPiece.class)).isEmpty(), "parado nao gasta");
        assertEquals(3, ExoActuators.needs(0.0, 55.0, true, EnumSet.allOf(ExoPiece.class)).size(), "trabalhando, so os bracos");
    }

    @Test
    void batteryCarriesTheLoadWithMotorLosses() {
        List<ExoActuators.Need> needs = ExoActuators.needs(4.3, 55.0, false, EnumSet.allOf(ExoPiece.class));
        ExoActuators.Request r = ExoActuators.request(needs, worn(), Map.of(), 0.0, 1.0);
        assertEquals(r.total() / 0.80, r.electricWanted(), 1e-9);
        ExoActuators.Step s = ExoActuators.finish(r, r.electricWanted(), worn(), Map.of(), 1.0, AMBIENT);
        assertEquals(1.0, s.legs(), 1e-9);
        ExoActuators.Step half = ExoActuators.finish(r, r.electricWanted() / 2, worn(), Map.of(), 1.0, AMBIENT);
        assertEquals(0.5, half.legs(), 1e-9);
        assertTrue(s.kelvin().get(ExoPiece.LEGGINGS) > AMBIENT, "os motores das calcas esquentam");
        assertTrue(s.worn().get(ExoPiece.LEGGINGS).mechanism() < 1.0, "e gastam o mecanismo");
    }

    @Test
    void flywheelPaysFirstAndNeedsNoBattery() {
        List<ExoActuators.Need> needs = ExoActuators.needs(4.3, 55.0, false, EnumSet.allOf(ExoPiece.class));
        ExoActuators.Request r = ExoActuators.request(needs, worn(), Map.of(), 60_000.0, 1.0);
        assertEquals(0.0, r.electricWanted(), 1e-9);
        ExoActuators.Step s = ExoActuators.finish(r, 0.0, worn(), Map.of(), 1.0, AMBIENT);
        assertEquals(1.0, s.legs(), 1e-9); // sem bateria, so com o volante
        assertEquals(r.total() / 0.90, s.flywheelUsed(), 1e-9);
    }

    @Test
    void heavyLoadHitsTheRatedTorque() {
        List<ExoActuators.Need> needs = ExoActuators.needs(0.5, 400.0, false, EnumSet.allOf(ExoPiece.class)); // devagar e muito peso
        ExoActuators.Need knee = needs.stream().filter(n -> n.joint() == ExoJoint.KNEE).findFirst().orElseThrow();
        assertTrue(knee.torque() > 60.0, "o joelho pediria " + knee.torque() + " N·m");
        ExoActuators.Request r = ExoActuators.request(needs, worn(), Map.of(), 0.0, 1.0);
        assertEquals(ExoActuators.power(60.0, knee.rpm()), r.can().get(ExoJoint.KNEE), 1e-9);
        assertTrue(ExoActuators.finish(r, r.electricWanted(), worn(), Map.of(), 1.0, AMBIENT).legs() < 1.0, "acima do torque nominal ajuda so em parte");
    }

    @Test
    void heatDeratesAndWearCostsEfficiency() {
        assertEquals(1.0, ExoActuators.derate(340.0));
        assertEquals(0.5, ExoActuators.derate(363.15), 1e-9);
        assertEquals(0.0, ExoActuators.derate(380.0));
        Map<ExoPiece, Double> hot = Map.of(ExoPiece.LEGGINGS, 380.0, ExoPiece.BOOTS, 380.0);
        List<ExoActuators.Need> needs = ExoActuators.needs(4.3, 55.0, false, EnumSet.allOf(ExoPiece.class));
        assertEquals(0.0, ExoActuators.request(needs, worn(), hot, 0.0, 1.0).total(), 1e-9, "superaquecido para");
        assertEquals(0.8 * 0.6, ExoActuators.wornEfficiency(0.8, new ExoCondition(1.0, 0.0)), 1e-9);
        Map<ExoPiece, ExoCondition> seized = worn();
        seized.put(ExoPiece.LEGGINGS, new ExoCondition(1.0, 0.0));
        assertTrue(ExoActuators.request(needs, seized, Map.of(), 0.0, 1.0).can().keySet().stream().noneMatch(j -> j.piece() == ExoPiece.LEGGINGS));
    }

    @Test
    void flywheelChargesAndCoasts() {
        assertEquals(2000.0, ExoFlywheel.chargeWatts(0.0, 1.0));
        assertEquals(1800.0, ExoFlywheel.charged(0.0, 2000.0, 1.0), 1e-9);
        assertEquals(60_000.0, ExoFlywheel.charged(59_900.0, 2000.0, 1.0), 1e-9);
        assertEquals(0.0, ExoFlywheel.chargeWatts(60_000.0, 1.0));
        assertEquals(60_000.0 * Math.exp(-0.002 * 60), ExoFlywheel.coast(60_000.0, 60.0), 1e-6);
    }
}
