package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.metallurgy.*;
import com.mechanica.industrial.metallurgy.MetallurgyDefinitions.*;
import com.mechanica.thermal.combustion.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Le os arquivos de metalurgia do mod e faz cada liga e cada peca de verdade na simulacao. */
class MetallurgyFilesTest {
    private static final Path DATA = Path.of("src/main/resources/data/mechanica/mechanica");
    private static final double DT = 0.05;

    private static List<String> files(String dir) throws IOException {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.walk(DATA.resolve(dir))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                out.add(Files.readString(p));
            }
        }
        assertFalse(out.isEmpty());
        return out;
    }

    private static double number(String json, String key, double otherwise) {
        Matcher m = Pattern.compile("\"" + key + "\":\\s*([-0-9.eE+]+)").matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : otherwise;
    }

    private static String text(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static final Map<String, Double> DENSITY = new HashMap<>();

    private static MeltProperties melt(String id) {
        try {
            String json = Files.readString(DATA.resolve("material").resolve(id.substring(id.indexOf(':') + 1) + ".json"));
            DENSITY.put(id, number(json, "density", 0));
            return new MeltProperties(number(json, "specific_heat", 0), number(json, "melting_point", Double.POSITIVE_INFINITY), number(json, "latent_heat", 0));
        } catch (IOException e) {
            throw new IllegalArgumentException("material sem arquivo: " + id, e);
        }
    }

    private static List<Alloy> alloys() throws IOException {
        List<Alloy> out = new ArrayList<>();
        for (String json : files("alloy")) {
            Map<String, Double> parts = new HashMap<>();
            Matcher m = Pattern.compile("\"(mechanica:[a-z_]+)\":\\s*([0-9.]+)").matcher(json);
            while (m.find()) {
                parts.put(m.group(1), Double.parseDouble(m.group(2)));
            }
            AlloyRecipe r = new AlloyRecipe(text(json, "result"), parts, number(json, "min_kelvin", 0), number(json, "rate", 0.5));
            assertEquals(List.of(), r.validate());
            out.add(r.toAlloy());
        }
        return out;
    }

    private static FuelSupply coal() {
        return new FuelSupply() {
            @Override
            public Optional<FuelSpec> peek() {
                return Optional.of(new FuelSpec(FuelKind.COAL, 4e6));
            }

            @Override
            public void take() {}
        };
    }

    @Test
    void everyAlloyFormsAndEveryCastingFits() throws IOException {
        Set<String> obtainable = new HashSet<>();
        for (String json : files("charge")) {
            Charge c = new Charge(text(json, "item"), text(json, "material"), number(json, "ingots", 1));
            assertEquals(List.of(), c.validate());
            melt(c.material());
            assertTrue(MetalUnits.kilograms(c.ingots(), DENSITY.get(c.material())) <= Foundry.MAX_KILOGRAMS, c.toString());
            obtainable.add(c.material());
        }
        List<Alloy> alloys = alloys();
        for (Alloy a : alloys) {
            Foundry f = new Foundry(Foundry.crucible(293, MetallurgyFilesTest::melt), FireboxState.EMPTY);
            a.parts().forEach((id, share) -> f.charge().add(id, 6 * share, 293));
            for (int i = 0; i < 20 * 600; i++) {
                f.tick(true, coal(), alloys, 293, DT);
            }
            assertTrue(f.charge().meltedKilograms(a.result()) > 5.99, a.result() + " " + f.charge().contents());
            obtainable.add(a.result());
        }
        for (String json : files("casting")) {
            Casting c = new Casting(text(json, "material"), text(json, "mold"), number(json, "ingots", 0), text(json, "output"), 1);
            assertEquals(List.of(), c.validate());
            assertTrue(obtainable.contains(c.material()), json);
            assertTrue(melt(c.material()).melts(), json);
            assertTrue(MetalUnits.kilograms(c.ingots(), DENSITY.get(c.material())) <= Foundry.MAX_KILOGRAMS, json);
        }
    }

    @Test
    void handfulsOfItemsMatchTheRecipes() {
        // 8 ferros + 1 po de carvao; 1 cobre + 1 redstone
        melt("mechanica:iron");
        melt("mechanica:coal");
        melt("mechanica:copper");
        melt("mechanica:redstone");
        double iron = MetalUnits.kilograms(8, DENSITY.get("mechanica:iron"));
        double carbon = MetalUnits.kilograms(1, DENSITY.get("mechanica:coal"));
        assertEquals(0.02, carbon / (iron + carbon), 0.001);
        double copper = MetalUnits.kilograms(1, DENSITY.get("mechanica:copper"));
        double redstone = MetalUnits.kilograms(1, DENSITY.get("mechanica:redstone"));
        assertEquals(0.218, redstone / (copper + redstone), 0.001);
        // e rendem lingotes inteiros
        assertTrue((iron + carbon) / MetalUnits.kilograms(1, 7850) > 8);
    }

    @Test
    void treatmentsReachTheirTemperature() throws IOException {
        for (String json : files("heat_treatment")) {
            Treatment t = new Treatment(text(json, "input"), text(json, "output"), text(json, "material"), number(json, "ingots", 0),
                    number(json, "soak_kelvin", 0), number(json, "soak_seconds", 0), json.contains("\"quench\": true"));
            assertEquals(List.of(), t.validate());
            MeltProperties m = melt(t.material());
            assertTrue(t.soakKelvin() < m.meltingKelvin());
            TreatmentFurnace f = new TreatmentFurnace(new TreatmentFurnace.State(TreatmentFurnace.Phase.EMPTY, 293, 0), FireboxState.EMPTY);
            f.load(293);
            double seconds = 0;
            while (f.state().phase() != TreatmentFurnace.Phase.DONE && seconds < 600) {
                f.tick(t.toTreatment(), MetalUnits.kilograms(t.ingots(), DENSITY.get(t.material())), m.specificHeat(), true, true, coal(), 293, DT);
                seconds += DT;
            }
            assertTrue(seconds < 300, json + seconds);
        }
    }
}
