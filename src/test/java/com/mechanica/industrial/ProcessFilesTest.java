package com.mechanica.industrial;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.industrial.machine.MachineWork;
import com.mechanica.industrial.processing.ProcessDefinition;
import com.mechanica.industrial.processing.ProcessKind;
import com.mechanica.industrial.processing.ProcessMath;
import com.mechanica.materials.PhysicalProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Le os processos do mod e confere se cada maquina da conta do que promete. */
class ProcessFilesTest {
    private static final Path DATA = Path.of("src/main/resources/data/mechanica/mechanica");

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

    private static ProcessDefinition read(String json) {
        ProcessDefinition.Custom custom = json.contains("\"properties\"") ? new ProcessDefinition.Custom(number(json, "density", 0),
                number(json, "hardness", 0), number(json, "tensile_mpa", 0)) : ProcessDefinition.Custom.NONE;
        return new ProcessDefinition(text(json, "machine"),
                objects(json, "inputs").stream().map(o -> new ProcessDefinition.Ingredient(text(o, "item"), (int) number(o, "count", 1))).toList(),
                objects(json, "outputs").stream().map(o -> new ProcessDefinition.Product(text(o, "item"), (int) number(o, "count", 1), number(o, "chance", 1))).toList(),
                text(json, "material"), custom, number(json, "volume", 0), number(json, "feed_mm", 0), number(json, "product_mm", 0), number(json, "strain", 0));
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
    void everyFileIsValidAndDoableInReasonableTime() throws IOException {
        Map<String, Integer> perMachine = new TreeMap<>();
        Map<String, String> inputs = new HashMap<>();
        List<Path> files;
        try (Stream<Path> s = Files.walk(DATA.resolve("process"))) {
            files = s.filter(p -> p.toString().endsWith(".json")).toList();
        }
        for (Path file : files) {
            ProcessDefinition d = read(Files.readString(file));
            assertEquals(List.of(), d.validate(), file.toString());
            ProcessKind kind = ProcessKind.byId(d.machine()).orElseThrow();
            MachineWork.Job job = ProcessMath.job("x", kind, d, d.material().isEmpty() ? null : material(d.material()));
            assertTrue(job.strengthPascals() <= kind.spec().strengthPascals(), "duro demais: " + file);
            assertTrue(job.massKg() <= kind.spec().batchKg(), "pesado demais: " + file + " " + job.massKg());
            double seconds = job.joules() / kind.spec().ratedWatts();
            assertTrue(seconds > 0.3 && seconds < 120, file + ": " + seconds + " s");
            assertTrue(inputs.put(d.machine() + d.inputs(), file.toString()) == null, "entrada repetida: " + file);
            perMachine.merge(d.machine(), 1, Integer::sum);
        }
        assertEquals(ProcessKind.values().length, perMachine.size());
    }
}
