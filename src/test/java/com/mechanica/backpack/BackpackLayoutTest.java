package com.mechanica.backpack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Os espacos da mochila, as geracoes e o peso. */
class BackpackLayoutTest {
    @Test
    void fiftyFiveSlotsInThreeGroups() {
        assertEquals(55, BackpackLayout.SIZE);
        assertEquals(BackpackLayout.Kind.MAIN, BackpackLayout.kind(0));
        assertEquals(BackpackLayout.Kind.MAIN, BackpackLayout.kind(44));
        assertEquals(BackpackLayout.Kind.SIDE, BackpackLayout.kind(45));
        assertEquals(BackpackLayout.Kind.UPGRADE, BackpackLayout.kind(54));
        assertNull(BackpackLayout.compartment(10));
        for (BackpackLayout.Compartment c : BackpackLayout.Compartment.values()) {
            assertEquals(c, BackpackLayout.compartment(c.slot()));
        }
    }

    @Test
    void generationsUnlockUpgradesOneByOne() {
        for (BackpackGeneration g : BackpackGeneration.values()) {
            int open = 0;
            for (int i = BackpackLayout.FIRST_UPGRADE; i < BackpackLayout.SIZE; i++) {
                open += BackpackLayout.unlocked(i, g) ? 1 : 0;
            }
            assertEquals(g.level(), open);
            assertTrue(BackpackLayout.unlocked(0, g) && BackpackLayout.unlocked(45, g)); // armazenamento igual em todas
        }
        assertEquals(BackpackGeneration.MK5, BackpackGeneration.of(9));
        assertNull(BackpackGeneration.MK5.next());
        assertEquals("MK-IV", BackpackGeneration.MK4.label());
    }

    @Test
    void theChestplateMustKeepUp() {
        assertTrue(BackpackGeneration.MK1.fits(1));
        assertFalse(BackpackGeneration.MK3.fits(2));
        assertTrue(BackpackGeneration.MK5.fits(4)); // a MK-V ainda vai no ultimo peitoral
        // mais nova e mais leve, exceto a MK-II que ganha o barramento eletrico
        assertTrue(BackpackGeneration.MK5.frameKg() < BackpackGeneration.MK1.frameKg());
        assertTrue(BackpackGeneration.MK2.frameKg() > BackpackGeneration.MK1.frameKg());
    }

    @Test
    void contentWeighsByHowFullEachStackIs() {
        int[] counts = new int[55];
        int[] max = new int[55];
        java.util.Arrays.fill(max, 64);
        counts[0] = 64;
        counts[1] = 32;
        max[2] = 1;
        counts[2] = 1; // uma ferramenta conta como pilha cheia
        assertEquals(0.5 + 0.25 + 0.5, BackpackLayout.contentKg(counts, max), 1e-9);
        java.util.Arrays.fill(counts, 64);
        assertEquals(27.5, BackpackLayout.contentKg(counts, max), 1e-9);
    }

    @Test
    void tenShulkerModulesHoldSeventeenThousandItems() {
        assertEquals(1728, BackpackLayout.MODULE_ITEMS);
        assertEquals(17_280, BackpackLayout.BAYS * BackpackLayout.MODULE_ITEMS);
        assertEquals(5, BackpackLayout.BAY_GENERATION);
    }
}
