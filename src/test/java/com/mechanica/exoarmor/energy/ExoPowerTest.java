package com.mechanica.exoarmor.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Distribuicao de energia, prioridades, perfis e recuperacao da exoarmadura. */
class ExoPowerTest {
    private static final Set<ExoLoad> ALL = EnumSet.allOf(ExoLoad.class);

    @Test
    void everythingRunsWithEnoughPower() {
        ExoPower.Plan p = ExoPower.plan(ALL, ExoProfile.BALANCED, 2000.0, 1.0);
        assertEquals(ALL, p.on());
        assertEquals(12 + 6 + 3 + 10 + 8, p.watts(), 1e-9);
        assertTrue(p.shed().isEmpty());
    }

    @Test
    void noProcessorNoElectronics() {
        Set<ExoLoad> noChest = EnumSet.of(ExoLoad.HUD, ExoLoad.THERMAL);
        ExoPower.Plan p = ExoPower.plan(noChest, ExoProfile.BALANCED, 2000.0, 1.0);
        assertTrue(p.on().isEmpty());
        assertEquals(0.0, p.watts());
        assertTrue(ExoPower.plan(ALL, ExoProfile.BALANCED, 5.0, 1.0).on().isEmpty(), "5 W nao seguram o processador");
    }

    @Test
    void lowPowerShedsTheEndOfTheList() {
        ExoPower.Plan p = ExoPower.plan(ALL, ExoProfile.BALANCED, 25.0, 1.0); // 12 + 6 + 3 = 21; o resto nao cabe
        assertEquals(EnumSet.of(ExoLoad.PROCESSOR, ExoLoad.HUD, ExoLoad.THERMAL), p.on());
        assertTrue(p.shed().contains(ExoLoad.NIGHT_VISION) && p.shed().contains(ExoLoad.ENTITY_ID));
        ExoPower.Plan explore = ExoPower.plan(ALL, ExoProfile.EXPLORATION, 26.0, 1.0); // explorar poe a visao noturna antes
        assertTrue(explore.on().contains(ExoLoad.NIGHT_VISION));
        assertFalse(explore.on().contains(ExoLoad.THERMAL));
    }

    @Test
    void belowTheReserveOnlyEssentialsStay() {
        ExoPower.Plan p = ExoPower.plan(ALL, ExoProfile.BALANCED, 2000.0, 0.10);
        assertEquals(EnumSet.of(ExoLoad.PROCESSOR, ExoLoad.HUD, ExoLoad.THERMAL), p.on());
        assertEquals(EnumSet.of(ExoLoad.PROCESSOR, ExoLoad.HUD, ExoLoad.THERMAL), ExoPower.plan(ALL, ExoProfile.ECONOMY, 2000.0, 0.4).on());
    }

    @Test
    void profilesOnlyReorderAndNeverAddPower() {
        for (ExoProfile profile : ExoProfile.values()) {
            ExoPower.Plan p = ExoPower.plan(ALL, profile, 30.0, 1.0);
            assertTrue(p.watts() <= 30.0, profile.name());
            assertTrue(p.on().contains(ExoLoad.PROCESSOR), profile.name());
        }
        assertFalse(ExoPower.plan(ALL, ExoProfile.MOBILITY, 2000.0, 1.0).on().contains(ExoLoad.NIGHT_VISION), "mobilidade desliga a visao noturna");
        assertEquals(ExoProfile.BALANCED, ExoProfile.ECONOMY.next());
    }

    @Test
    void regenReturnsOnlyAPart() {
        assertEquals(450.0, ExoRegen.landing(1500.0), 1e-9);
        assertEquals(0.0, ExoRegen.landing(-5.0));
        assertEquals(109 * 9.81 * 3 * 0.10, ExoRegen.descent(109, 3.0), 1e-9);
        assertEquals(0.0, ExoRegen.descent(109, -3.0), "subir nao gera");
    }

    @Test
    void batteryPaysForTheLoadsAndTakesTheRegen() {
        com.mechanica.electrical.storage.BatteryTier tier = com.mechanica.electrical.storage.BatteryTier.BASIC;
        com.mechanica.electrical.storage.BatteryState full = new com.mechanica.electrical.storage.BatteryState(5.0e5, 298.15, 1.0, 0.0);
        ExoElectrics.Step s = ExoElectrics.step(tier, full, ALL, ExoProfile.BALANCED, 0.0, 1.0);
        double used = full.storedJoules() - s.battery().storedJoules();
        assertTrue(used > 39.0 && used < 39.0 / 0.85, "39 W por 1 s com a perda da bateria: " + used);
        ExoElectrics.Step back = ExoElectrics.step(tier, full, ALL, ExoProfile.BALANCED, 450.0, 1.0); // uma queda amortecida
        assertTrue(back.battery().storedJoules() > full.storedJoules(), "a queda carregou mais do que as cargas gastaram");
        assertTrue(back.battery().storedJoules() - full.storedJoules() < 450.0 - 39.0, "a carga tem perda");
        com.mechanica.electrical.storage.BatteryState empty = new com.mechanica.electrical.storage.BatteryState(0.0, 298.15, 1.0, 0.0);
        assertTrue(ExoElectrics.step(tier, empty, ALL, ExoProfile.BALANCED, 0.0, 1.0).plan().on().isEmpty(), "bateria vazia: nada liga");
        assertTrue(ExoElectrics.step(tier, empty, ALL, ExoProfile.BALANCED, 40.0, 1.0).plan().on().contains(ExoLoad.PROCESSOR), "vazia, mas o gerador segura o processador");
        assertTrue(ExoElectrics.fits(tier) && !ExoElectrics.fits(com.mechanica.electrical.storage.BatteryTier.INDUSTRIAL));
    }

    @Test
    void actuatorsGetWhatIsLeftByProfile() {
        com.mechanica.electrical.storage.BatteryTier tier = com.mechanica.electrical.storage.BatteryTier.BASIC;
        com.mechanica.electrical.storage.BatteryState full = new com.mechanica.electrical.storage.BatteryState(9.0e5, 298.15, 1.0, 0.0);
        assertEquals(400.0, ExoElectrics.step(tier, full, ALL, ExoProfile.BALANCED, 0.0, 1.0, 400.0).actuatorWatts(), 1e-9);
        assertEquals(160.0, ExoElectrics.step(tier, full, ALL, ExoProfile.ECONOMY, 0.0, 1.0, 400.0).actuatorWatts(), 1e-9); // economia: 40%
        assertEquals(2000.0 - 39.0, ExoElectrics.step(tier, full, ALL, ExoProfile.BALANCED, 0.0, 1.0, 5000.0).actuatorWatts(), 1e-6, "limite de descarga");
        com.mechanica.electrical.storage.BatteryState low = new com.mechanica.electrical.storage.BatteryState(1.0e5, 298.15, 1.0, 0.0);
        assertEquals(0.0, ExoElectrics.step(tier, low, ALL, ExoProfile.BALANCED, 0.0, 1.0, 400.0).actuatorWatts(), "abaixo da reserva os motores param");
    }
}
