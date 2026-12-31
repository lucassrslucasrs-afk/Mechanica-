package com.mechanica.exoarmor.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.electrical.storage.BatteryState;
import com.mechanica.electrical.storage.BatteryTier;
import com.mechanica.exoarmor.core.ExoCondition;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.core.ExoWear;
import com.mechanica.exoarmor.energy.ExoElectrics;
import com.mechanica.exoarmor.energy.ExoLoad;
import com.mechanica.exoarmor.energy.ExoProfile;
import com.mechanica.exoarmor.mechanics.ExoActuators;
import com.mechanica.exoarmor.mechanics.ExoJoint;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Encaixe dos modulos e componentes e o que cada um muda. */
class ExoModulesTest {
    private static ExoLoadout with(ExoPiece piece, ExoParts parts) {
        return new ExoLoadout(Map.of(piece, parts));
    }

    @Test
    void twelveSlotsInAll() {
        int slots = 0;
        for (ExoPiece p : ExoPiece.values()) {
            slots += p.moduleSlots();
        }
        assertEquals(12, slots);
        assertEquals(10, ExoModule.values().length);
        for (ExoPiece p : ExoPiece.values()) {
            assertEquals(3, java.util.Arrays.stream(ExoUpgrade.values()).filter(u -> u.piece() == p).count(), p + " tem tres componentes");
        }
    }

    @Test
    void compatibilityRules() {
        ExoParts helmet = ExoParts.EMPTY;
        assertEquals(ExoParts.Problem.WRONG_PIECE, helmet.check(ExoPiece.HELMET, ExoModule.THRUSTER), "propulsor no capacete nao");
        assertNull(helmet.check(ExoPiece.HELMET, ExoModule.ADV_SENSOR));
        helmet = helmet.with(ExoModule.ADV_SENSOR);
        assertEquals(ExoParts.Problem.LIMIT, helmet.check(ExoPiece.HELMET, ExoModule.ADV_SENSOR), "um sensor por peca");
        helmet = helmet.with(ExoModule.PLATING);
        assertEquals(ExoParts.Problem.FULL, helmet.check(ExoPiece.HELMET, ExoModule.PLATING), "capacete tem 2 espacos");
        ExoParts chest = ExoParts.EMPTY.with(ExoModule.PLATING);
        assertNull(chest.check(ExoPiece.CHESTPLATE, ExoModule.PLATING), "blindagem vai em dobro");
        assertEquals(ExoParts.Problem.WRONG_PIECE, chest.check(ExoPiece.CHESTPLATE, ExoUpgrade.VISOR));
        chest = chest.with(ExoUpgrade.CORE);
        assertEquals(ExoParts.Problem.HAS_IT, chest.check(ExoPiece.CHESTPLATE, ExoUpgrade.CORE));
        ExoParts.Removal r = chest.removeLast();
        assertEquals(ExoModule.PLATING, r.module(), "sai primeiro o ultimo modulo");
        ExoParts.Removal r2 = r.parts().removeLast();
        assertEquals(ExoUpgrade.CORE, r2.upgrade(), "depois os componentes");
        assertTrue(r2.parts().isEmpty());
        assertNull(r2.parts().removeLast());
    }

    @Test
    void basicIsTheMk1() {
        ExoLoadout b = ExoLoadout.BASIC;
        assertEquals(12.0, b.processorWatts());
        assertEquals(6.0, b.visorWatts());
        assertEquals(24.0, b.idRange());
        assertEquals(1.0, b.torque(ExoJoint.KNEE));
        assertEquals(ExoActuators.MOTOR_EFFICIENCY, b.motorEfficiency(ExoPiece.LEGGINGS));
        assertEquals(0.30, b.miningAssist());
        assertEquals(0.0, b.thrust());
        assertEquals(0.0, b.massKg());
    }

    @Test
    void amplifierAndPistonsRaiseTheTorque() {
        ExoLoadout l = with(ExoPiece.LEGGINGS, ExoParts.EMPTY.with(ExoModule.MECH_AMPLIFIER).with(ExoUpgrade.PISTONS));
        assertEquals(1.5 * 1.4, l.torque(ExoJoint.KNEE), 1e-12);
        assertEquals(1.0, l.torque(ExoJoint.ANKLE), "o amplificador das calcas nao mexe nas botas");
        assertEquals(0.80 * 0.95, l.motorEfficiency(ExoPiece.LEGGINGS), 1e-12, "redutor perde 5%");
        // carga pesada: a basica bate no torque nominal, a melhorada entrega tudo
        Map<ExoPiece, ExoCondition> worn = new EnumMap<>(ExoPiece.class);
        worn.put(ExoPiece.LEGGINGS, ExoCondition.NEW);
        List<ExoActuators.Need> needs = ExoActuators.needs(1.0, 400.0, false, worn.keySet());
        ExoActuators.Request basic = ExoActuators.request(needs, worn, Map.of(), 0.0, 1.0);
        ExoActuators.Request strong = ExoActuators.request(needs, worn, Map.of(), 0.0, 1.0, l);
        assertTrue(strong.total() > basic.total() * 1.3, basic.total() + " -> " + strong.total());
    }

    @Test
    void betterPartsSaveEnergy() {
        ExoLoadout l = with(ExoPiece.HELMET, ExoParts.EMPTY.with(ExoUpgrade.PROCESSOR).with(ExoUpgrade.VISOR));
        Set<ExoLoad> all = EnumSet.of(ExoLoad.PROCESSOR, ExoLoad.HUD);
        BatteryState full = new BatteryState(BatteryTier.BASIC.spec().capacityJoules(), ExoElectrics.BACK_KELVIN, 1.0, 0.0);
        double plain = ExoElectrics.step(BatteryTier.BASIC, full, all, ExoProfile.BALANCED, 0.0, 1.0).plan().watts();
        ExoElectrics.Extras ex = new ExoElectrics.Extras(load -> load == ExoLoad.PROCESSOR ? l.processorWatts() : load == ExoLoad.HUD ? l.visorWatts() : load.watts(), 0.0, 0.0);
        double better = ExoElectrics.step(BatteryTier.BASIC, full, all, ExoProfile.BALANCED, 0.0, 1.0, 0.0, ex).plan().watts();
        assertEquals(18.0, plain, 1e-9);
        assertEquals(10.0, better, 1e-9);
    }

    @Test
    void modulesPayAfterTheElectronicsAndOnlyAboveReserve() {
        BatteryState full = new BatteryState(BatteryTier.BASIC.spec().capacityJoules(), ExoElectrics.BACK_KELVIN, 1.0, 0.0);
        ExoElectrics.Extras ex = new ExoElectrics.Extras(ExoLoad::watts, 0.0, 23.0);
        ExoElectrics.Step s = ExoElectrics.step(BatteryTier.BASIC, full, EnumSet.of(ExoLoad.PROCESSOR), ExoProfile.BALANCED, 0.0, 1.0, 0.0, ex);
        assertEquals(23.0, s.moduleWatts(), 1e-9);
        BatteryState low = new BatteryState(BatteryTier.BASIC.spec().capacityJoules() * 0.3, ExoElectrics.BACK_KELVIN, 1.0, 0.0);
        assertEquals(0.0, ExoElectrics.step(BatteryTier.BASIC, low, EnumSet.of(ExoLoad.PROCESSOR), ExoProfile.ECONOMY, 0.0, 1.0, 0.0, ex).moduleWatts(), "abaixo da reserva da economia");
    }

    @Test
    void distributorLetsTheMotorsUseMore() {
        BatteryState full = new BatteryState(BatteryTier.BASIC.spec().capacityJoules(), ExoElectrics.BACK_KELVIN, 1.0, 0.0);
        Set<ExoLoad> on = EnumSet.of(ExoLoad.PROCESSOR);
        double plain = ExoElectrics.step(BatteryTier.BASIC, full, on, ExoProfile.ECONOMY, 0.0, 1.0, 100.0).actuatorWatts();
        double more = ExoElectrics.step(BatteryTier.BASIC, full, on, ExoProfile.ECONOMY, 0.0, 1.0, 100.0, new ExoElectrics.Extras(ExoLoad::watts, 0.2, 0.0)).actuatorWatts();
        assertEquals(40.0, plain, 1e-9);
        assertEquals(60.0, more, 1e-9);
    }

    @Test
    void biggerDampersHoldMore() {
        Map<ExoPiece, ExoCondition> worn = new EnumMap<>(ExoPiece.class);
        worn.put(ExoPiece.LEGGINGS, ExoCondition.NEW);
        worn.put(ExoPiece.BOOTS, ExoCondition.NEW);
        ExoLoadout l = new ExoLoadout(Map.of(ExoPiece.LEGGINGS, ExoParts.EMPTY.with(ExoUpgrade.DAMPERS), ExoPiece.BOOTS, ExoParts.EMPTY.with(ExoUpgrade.CONTACT_SENSORS)));
        double plain = ExoWear.land(10.0, worn).absorbedJoules();
        double better = ExoWear.land(10.0, worn, l.dampers(), 0.0).absorbedJoules();
        assertEquals(1500.0, plain, 1e-6);
        assertEquals(900 * 1.55 + 600 * 1.5, better, 1e-6);
    }

    @Test
    void coolerKeepsTheMotorsCooler() {
        Map<ExoPiece, ExoCondition> worn = new EnumMap<>(ExoPiece.class);
        worn.put(ExoPiece.LEGGINGS, ExoCondition.NEW);
        ExoLoadout cool = with(ExoPiece.LEGGINGS, ExoParts.EMPTY.with(ExoModule.COOLER));
        double hot = 300.0;
        double cold = 300.0;
        for (int i = 0; i < 600; i++) {
            List<ExoActuators.Need> needs = ExoActuators.needs(3.0, 80.0, false, worn.keySet());
            ExoActuators.Request a = ExoActuators.request(needs, worn, Map.of(ExoPiece.LEGGINGS, hot), 0.0, 1.0);
            hot = ExoActuators.finish(a, a.electricWanted(), worn, Map.of(ExoPiece.LEGGINGS, hot), 1.0, 293.15).kelvin().get(ExoPiece.LEGGINGS);
            ExoActuators.Request b = ExoActuators.request(needs, worn, Map.of(ExoPiece.LEGGINGS, cold), 0.0, 1.0, cool);
            cold = ExoActuators.finish(b, b.electricWanted(), worn, Map.of(ExoPiece.LEGGINGS, cold), 1.0, 293.15).kelvin().get(ExoPiece.LEGGINGS);
        }
        assertTrue(cold < hot - 5.0, hot + " / " + cold);
    }

    @Test
    void sensorsThrustAndMass() {
        ExoLoadout l = new ExoLoadout(Map.of(ExoPiece.HELMET, ExoParts.EMPTY.with(ExoModule.ADV_SENSOR).with(ExoUpgrade.SENSORS),
                ExoPiece.CHESTPLATE, ExoParts.EMPTY.with(ExoModule.THRUSTER).with(ExoModule.AUX_BATTERY),
                ExoPiece.BOOTS, ExoParts.EMPTY.with(ExoModule.THRUSTER).with(ExoUpgrade.AUX_THRUSTERS)));
        assertEquals(64.0, l.idRange());
        assertEquals(2.5, l.thrust());
        assertEquals(300_000.0, l.auxCapacity());
        assertEquals(1.0 + 4.0 + 6.0 + 4.0, l.massKg());
        assertEquals(8.0, l.moduleWatts());
    }
}
