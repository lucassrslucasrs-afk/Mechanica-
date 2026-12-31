package com.mechanica.exoarmor.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Protecao, desgaste, peso e amortecimento da exoarmadura MK-I. */
class ExoWearTest {
    private static Map<ExoPiece, ExoCondition> full() {
        Map<ExoPiece, ExoCondition> m = new EnumMap<>(ExoPiece.class);
        for (ExoPiece p : ExoPiece.values()) {
            m.put(p, ExoCondition.NEW);
        }
        return m;
    }

    @Test
    void fullSetSitsBetweenIronAndDiamond() {
        double armor = 0;
        double tough = 0;
        for (ExoPiece p : ExoPiece.values()) {
            armor += ExoWear.armor(p, ExoCondition.NEW);
            tough += ExoWear.toughness(p, ExoCondition.NEW);
        }
        assertEquals(19.0, armor, 1e-9);
        assertEquals(1.5, tough, 1e-9);
        assertEquals(12, java.util.Arrays.stream(ExoPiece.values()).mapToInt(ExoPiece::moduleSlots).sum());
    }

    @Test
    void wreckedStillProtectsALittle() {
        ExoCondition wrecked = new ExoCondition(0.0, 1.0);
        assertTrue(wrecked.wrecked());
        assertEquals(7 * 0.25, ExoWear.armor(ExoPiece.CHESTPLATE, wrecked), 1e-9); // protecao passiva continua
        assertEquals(7 * (0.25 + 0.75 * 0.5), ExoWear.armor(ExoPiece.CHESTPLATE, new ExoCondition(0.5, 0.0)), 1e-9);
    }

    @Test
    void hitsDentThePlatesNotTheMechanisms() {
        ExoCondition c = ExoWear.hit(ExoPiece.CHESTPLATE, ExoCondition.NEW, 20.0, 4);
        assertEquals(1.0 - 5.0 / 560.0, c.integrity(), 1e-12);
        assertEquals(1.0, c.mechanism(), 1e-12);
        ExoCondition worn = ExoCondition.NEW;
        for (int i = 0; i < 200; i++) {
            worn = ExoWear.hit(ExoPiece.HELMET, worn, 8.0, 4);
        }
        assertTrue(worn.wrecked(), "200 golpes de 8 em 4 pecas destroem o capacete (400 de 280)");
    }

    @Test
    void walkingWearsTheLegsSlowly() {
        ExoCondition c = ExoWear.walk(ExoCondition.NEW, 1000.0);
        assertEquals(0.98, c.mechanism(), 1e-12);
        assertEquals(1.0, c.integrity());
        assertTrue(ExoWear.walk(ExoCondition.NEW, 60_000.0).seized());
    }

    @Test
    void theFrameCarriesPartOfTheWeight() {
        Map<ExoPiece, ExoCondition> all = full();
        assertEquals(39.0 * 0.7, ExoWear.felt(all), 1e-9);
        assertEquals(39.0 * 0.7 * 0.003, ExoWear.speedPenalty(all), 1e-9);
        Map<ExoPiece, ExoCondition> noBoots = full();
        noBoots.remove(ExoPiece.BOOTS);
        assertFalse(ExoWear.frameCarries(noBoots));
        assertEquals(34.0, ExoWear.felt(noBoots), 1e-9);
        all.put(ExoPiece.LEGGINGS, new ExoCondition(0.0, 1.0));
        assertFalse(ExoWear.frameCarries(all), "estrutura destruida nao leva peso");
    }

    @Test
    void dampersSoftenFallsByEnergy() {
        Map<ExoPiece, ExoCondition> all = full();
        ExoWear.Landing l = ExoWear.land(10.0, all);
        double kg = 70.0 + 39.0;
        assertEquals(1500.0, l.absorbedJoules(), 1e-9); // calcas 900 + botas 600
        assertEquals(10.0 - 1500.0 / (kg * 9.81), l.fallBlocks(), 1e-9);
        assertTrue(l.worn().get(ExoPiece.LEGGINGS).mechanism() < 1.0);
        assertEquals(1.0, l.worn().get(ExoPiece.HELMET).mechanism(), "o capacete nao amortece");
        ExoWear.Landing small = ExoWear.land(0.5, all);
        assertEquals(0.0, small.fallBlocks(), 1e-12); // queda pequena some toda
        Map<ExoPiece, ExoCondition> seized = full();
        seized.put(ExoPiece.LEGGINGS, new ExoCondition(1.0, 0.0));
        seized.put(ExoPiece.BOOTS, new ExoCondition(1.0, 0.0));
        assertEquals(10.0, ExoWear.land(10.0, seized).fallBlocks(), 1e-12); // travado nao amortece
    }
}
