package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.machine.*;
import com.mechanica.industrial.machining.*;
import com.mechanica.industrial.machining.MachiningMath.Mounted;
import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.materials.PhysicalProperties;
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

class MachiningTest {
    private static final Path DATA = Path.of("src/main/resources/data/mechanica/mechanica");
    private static final PhysicalProperties STEEL = new PhysicalProperties(7850, 5.5, 650, 45, 6e6, 470, 900, 0.7);
    private static final PhysicalProperties IRON = new PhysicalProperties(7870, 4, 350, 80, 1e7, 449, 800, 0.5);
    private static final CuttingTool SOFT = new CuttingTool("a:steel", 5.5, 1.2);
    private static final CuttingTool HARD = new CuttingTool("a:hard", 7, 1);
    private static final CuttingTool DIAMOND = new CuttingTool("a:diamond", 10, 0.6);

    private static MachiningDefinition part(double cm3, double tolerance) {
        return new MachiningDefinition("lathe", List.of(new ProcessDefinition.Ingredient("a:b", 1)), List.of(new ProcessDefinition.Product("a:c", 1, 1)),
                "mechanica:steel", cm3, 0, tolerance);
    }

    private static MachineIssue.Kind refusal(MachiningDefinition d, PhysicalProperties m, Mounted t, double wear) {
        return MachiningMath.refusal(MachineTool.LATHE, d, m, t, wear).map(MachineIssue::kind).orElse(null);
    }

    private static double joules(MachiningDefinition d, PhysicalProperties m, Mounted t, double wear) {
        return MachiningMath.job("x", MachineTool.LATHE, d, m, t, wear).joules();
    }

    @Test
    void toolMustBeHarderThanTheMaterial() {
        MachiningDefinition d = part(25, 0.1);
        assertEquals(MachineIssue.Kind.NO_TOOL, refusal(d, STEEL, Mounted.NONE, 0));
        assertEquals(MachineIssue.Kind.TOOL_TOO_SOFT, refusal(d, STEEL, new Mounted(SOFT, 0), 0));
        assertTrue(refusal(d, IRON, new Mounted(SOFT, 0), 0) == null);
        assertTrue(refusal(d, STEEL, new Mounted(HARD, 0), 0) == null);
        assertTrue(MachiningMath.job("x", MachineTool.LATHE, d, STEEL, Mounted.NONE, 0).joules() > 0); // consultar sem ferramenta nao quebra
    }

    @Test
    void precisionCostsTimeAndWearRuinsIt() {
        Mounted fresh = new Mounted(HARD, 0);
        // 2,6 J/mm3 em aco
        assertEquals(65_000, joules(part(25, 0.05), STEEL, fresh, 0), 1);
        assertEquals(2.5 * 65_000, joules(part(25, 0.02), STEEL, fresh, 0), 1);
        assertTrue(joules(part(25, 0.02), STEEL, new Mounted(DIAMOND, 0), 0) < joules(part(25, 0.02), STEEL, fresh, 0));
        assertTrue(joules(part(25, 0.02), STEEL, new Mounted(HARD, 0.3), 0.1) > joules(part(25, 0.02), STEEL, fresh, 0));
        assertEquals(MachineIssue.Kind.TOO_IMPRECISE, refusal(part(25, 0.005), STEEL, fresh, 0));
        assertEquals(MachineIssue.Kind.TOO_IMPRECISE, refusal(part(25, 0.02), STEEL, new Mounted(HARD, 0.9), 0.9));
        assertTrue(refusal(part(25, 0.02), STEEL, new Mounted(HARD, 0), 0.4) == null); // ferramenta nova salva a maquina meio gasta
    }

    @Test
    void hardMaterialEatsTheTool() {
        double onIron = MachiningMath.toolDamage(MachineTool.LATHE, part(25, 1), IRON, HARD);
        double onSteel = MachiningMath.toolDamage(MachineTool.LATHE, part(25, 1), STEEL, HARD);
        assertTrue(onSteel > 1.8 * onIron);
        assertTrue(MachiningMath.toolDamage(MachineTool.LATHE, part(25, 1), STEEL, DIAMOND) < 0.5 * onSteel);
        assertEquals(0, MachiningMath.toolDamage(MachineTool.ASSEMBLER, part(25, 1), null, null), 0);
    }

    @Test
    void ownRefusalStopsTheMachineWithoutSpendingEnergy() {
        Machine m = new Machine(MachineTool.LATHE.spec(), MachineStatus.fresh(293));
        MachineWork work = new MachineWork() {
            @Override
            public Optional<Job> next() {
                return Optional.of(new Job("x", 100, 0, 0));
            }

            @Override
            public boolean hasRoom(Job job) {
                return true;
            }

            @Override
            public Optional<MachineIssue> refusal(Job job) {
                return Optional.of(MachineIssue.of(MachineIssue.Kind.TOOL_TOO_SOFT));
            }

            @Override
            public void complete(Job job) {
                throw new AssertionError("nao devia produzir");
            }
        };
        MachineEnvironment env = new MachineEnvironment(Map.of(com.mechanica.api.sensor.Quantity.ROTATION_SPEED, 260.0), Map.of(), 293, 1);
        MachineStep s = m.tick(env, work, 1e6, 0.05);
        assertEquals(MachineIssue.Kind.TOOL_TOO_SOFT, s.issue().kind());
        assertEquals(0, s.usedJoules(), 0);
    }

    // ---------- arquivos do mod ----------

    private static double number(String json, String key, double otherwise) {
        Matcher m = Pattern.compile("\"" + key + "\":\\s*([-0-9.eE+]+)").matcher(json);
        return m.find() ? Double.parseDouble(m.group(1)) : otherwise;
    }

    private static String text(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static List<String> objects(String json, String key) {
        Matcher block = Pattern.compile("\"" + key + "\":\\s*\\[(.*?)]", Pattern.DOTALL).matcher(json);
        assertTrue(block.find());
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("\\{[^}]*}").matcher(block.group(1));
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    private static List<String> files(String dir) throws IOException {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.walk(DATA.resolve(dir))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                out.add(Files.readString(p));
            }
        }
        return out;
    }

    private static PhysicalProperties material(String id) throws IOException {
        String json = Files.readString(DATA.resolve("material").resolve(id.substring(id.indexOf(':') + 1) + ".json"));
        Map<String, Double> values = new HashMap<>();
        for (String k : List.of("density", "hardness", "tensile_strength", "thermal_conductivity", "electrical_conductivity", "specific_heat",
                "max_operating_temperature", "wear_resistance")) {
            values.put(k, number(json, k, Double.NaN));
        }
        return PhysicalProperties.fromMap(values).orElseThrow();
    }

    @Test
    void everyBundledPartCanBeMadeWithSomeToolInReasonableTime() throws IOException {
        List<CuttingTool> tools = new ArrayList<>();
        for (String json : files("cutting_tool")) {
            CuttingTool t = new CuttingTool(text(json, "item"), number(json, "hardness", 0), number(json, "finish", 1));
            assertEquals(List.of(), t.validate());
            tools.add(t);
        }
        Set<String> machines = new HashSet<>();
        for (String json : files("machining")) {
            MachiningDefinition d = new MachiningDefinition(text(json, "machine"),
                    objects(json, "inputs").stream().map(o -> new ProcessDefinition.Ingredient(text(o, "item"), (int) number(o, "count", 1))).toList(),
                    objects(json, "outputs").stream().map(o -> new ProcessDefinition.Product(text(o, "item"), (int) number(o, "count", 1), number(o, "chance", 1))).toList(),
                    text(json, "material"), number(json, "removed_cm3", 0), number(json, "energy_j", 0), number(json, "tolerance_mm", 0));
            assertEquals(List.of(), d.validate(), json);
            MachineTool machine = MachineTool.byId(d.machine()).orElseThrow();
            machines.add(d.machine());
            PhysicalProperties m = machine.cuts() ? material(d.material()) : null;
            double best = Double.POSITIVE_INFINITY;
            for (Mounted t : machine.cuts() ? tools.stream().map(t -> new Mounted(t, 0)).toList() : List.of(Mounted.NONE)) {
                if (MachiningMath.refusal(machine, d, m, t, 0).isEmpty()) {
                    best = Math.min(best, MachiningMath.job("x", machine, d, m, t, 0).joules() / machine.spec().ratedWatts());
                }
            }
            assertTrue(best > 1 && best < 90, json + best + " s");
        }
        assertEquals(MachineTool.values().length, machines.size());
    }
}
