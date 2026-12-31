package com.mechanica.exoarmor.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mechanica.exoarmor.core.ExoGeneration;
import com.mechanica.exoarmor.core.ExoPiece;
import com.mechanica.exoarmor.modules.ExoModule;
import com.mechanica.exoarmor.modules.ExoParts;
import com.mechanica.exoarmor.modules.ExoUpgrade;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Etapas da estacao, geracoes e os arquivos de fabricacao. */
class ExoStationTest {
    @Test
    void stagesNeedMaterialThenEnergy() {
        ExoStationWork w = ExoStationWork.START;
        assertEquals(w, w.add(1e9, 100.0), "sem material a etapa nao anda");
        w = w.feed().add(60.0, 100.0);
        assertEquals(0, w.stage());
        assertEquals(0.6, w.progress(100.0), 1e-12);
        w = w.add(40.0, 100.0);
        assertEquals(1, w.stage());
        assertFalse(w.fed(), "a etapa seguinte pede o seu material");
        assertTrue(w.feed().add(200.0, 150.0).finished(2));
    }

    @Test
    void generationsImproveEverythingAndCostMore() {
        ExoGeneration prev = null;
        for (ExoGeneration g : ExoGeneration.values()) {
            if (prev != null) {
                assertTrue(g.armor() > prev.armor() && g.structure() > prev.structure() && g.torque() > prev.torque(), g.name());
                assertTrue(g.mass() < prev.mass() && g.motorEfficiency() > prev.motorEfficiency() && g.electronics() < prev.electronics(), g.name());
                assertTrue(ExoService.REPAIR.stage(g).energyJoules() > ExoService.REPAIR.stage(prev).energyJoules());
            }
            prev = g;
        }
        assertEquals(5, ExoGeneration.MK4.slots(ExoPiece.CHESTPLATE));
        assertEquals("MK-III", ExoGeneration.MK3.label());
    }

    @Test
    void generationGatesModules() {
        ExoParts p = ExoParts.EMPTY;
        assertEquals(ExoParts.Problem.GENERATION, p.check(ExoPiece.CHESTPLATE, ExoGeneration.MK1, ExoModule.THRUSTER));
        assertEquals(ExoParts.Problem.GENERATION, p.check(ExoPiece.CHESTPLATE, ExoGeneration.MK2, ExoModule.THRUSTER));
        assertEquals(null, p.check(ExoPiece.CHESTPLATE, ExoGeneration.MK3, ExoModule.THRUSTER));
        assertEquals(null, p.check(ExoPiece.CHESTPLATE, ExoGeneration.MK1, ExoModule.PLATING), "blindagem e mecanica: MK-I leva");
        assertEquals(ExoParts.Problem.GENERATION, p.check(ExoPiece.HELMET, ExoGeneration.MK1, ExoUpgrade.VISOR));
        ExoParts full = p.with(ExoModule.PLATING).with(ExoModule.STORAGE).with(ExoModule.MAGNET).with(ExoModule.COOLER);
        assertEquals(ExoParts.Problem.FULL, full.check(ExoPiece.CHESTPLATE, ExoGeneration.MK3, ExoModule.AUX_BATTERY));
        assertEquals(null, full.check(ExoPiece.CHESTPLATE, ExoGeneration.MK4, ExoModule.AUX_BATTERY), "MK-IV tem um espaco a mais");
    }

    /** Todo arquivo da estacao e valido e as cinco pecas tem as quatro geracoes. */
    @Test
    void blueprintFilesCoverEveryPieceAndGeneration() throws IOException {
        Path dir = Path.of("src/main/resources/data/mechanica/mechanica/exo_station");
        java.util.Set<String> have = new java.util.TreeSet<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(x -> x.toString().endsWith(".json")).toList()) {
                String json = Files.readString(f);
                String piece = json.replaceAll("(?s).*\"piece\":\\s*\"([a-z]+)\".*", "$1");
                String to = json.replaceAll("(?s).*\"to\":\\s*(\\d).*", "$1");
                int stages = json.split("\"name\"").length - 1;
                assertTrue(stages >= 3, f + " tem " + stages + " etapas");
                have.add(piece + to);
            }
        }
        java.util.Set<String> want = new java.util.TreeSet<>();
        for (ExoPiece p : ExoPiece.values()) {
            for (int g = 1; g <= 4; g++) {
                want.add(p.name().toLowerCase(java.util.Locale.ROOT) + g);
            }
        }
        assertEquals(want, have);
        assertEquals(List.of(), new ExoBlueprint(ExoPiece.HELMET, 0, 1, List.of(new ExoBlueprint.Stage("x", List.of(new ExoBlueprint.Ingredient("a:b", 1)), 1.0))).validate());
        assertFalse(new ExoBlueprint(ExoPiece.HELMET, 1, 3, List.of()).validate().isEmpty());
    }
}
