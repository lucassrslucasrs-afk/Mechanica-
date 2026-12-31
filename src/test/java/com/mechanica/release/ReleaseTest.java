package com.mechanica.release;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.testing.Json;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** O que vai no JAR esta completo: texturas, modelos, textos e configuracoes. */
class ReleaseTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mechanica");
    private static final Path DATA = Path.of("src/main/resources/data/mechanica");
    private static final Path CODE = Path.of("src/main/java/com/mechanica");
    private static final Pattern OWN_REFERENCE = Pattern.compile("\"mechanica:((?:block|item)/[a-z0-9_/]+)\"");
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?s|%%");
    private static final Pattern CONFIG_KEY = Pattern.compile("(?:push|define|defineEnum|defineInRange)\\(\"([A-Za-z]+)\"");

    private static List<Path> files(Path folder, String ending) throws IOException {
        try (Stream<Path> all = Files.walk(folder)) {
            return all.filter(p -> p.toString().endsWith(ending)).sorted().toList();
        }
    }

    private static Set<String> names(Path folder) throws IOException {
        Set<String> out = new TreeSet<>();
        for (Path p : files(folder, ".json")) {
            out.add(p.getFileName().toString().replace(".json", ""));
        }
        return out;
    }

    private static Map<String, Object> language(String code) throws IOException {
        return Json.object(Json.parse(Files.readString(ASSETS.resolve("lang/" + code + ".json"))));
    }

    private static List<String> placeholders(Object text) {
        List<String> out = new ArrayList<>();
        for (Matcher m = PLACEHOLDER.matcher(text.toString()); m.find(); ) {
            out.add(m.group());
        }
        return out.stream().sorted().toList();
    }

    @Test
    void texturesAreVanillaSized() throws IOException {
        for (Path p : files(ASSETS.resolve("textures"), ".png")) {
            if (p.startsWith(ASSETS.resolve("textures/gui"))) {
                continue; // telas e painel: tamanho livre
            }
            if (p.startsWith(ASSETS.resolve("textures/models"))) {
                continue; // armaduras vestidas: a textura e desdobrada como a de um bicho, tamanho do modelo
            }
            BufferedImage image = ImageIO.read(p.toFile());
            boolean animated = Files.exists(Path.of(p + ".mcmeta"));
            assertEquals(16, image.getWidth(), p.toString());
            assertEquals(0, image.getHeight() % 16, p.toString());
            assertEquals(animated, image.getHeight() > 16, p.toString()); // quadros um embaixo do outro
        }
    }

    /** Limites do jogo para modelos: fora deles o arquivo inteiro e recusado. */
    @Test
    void modelsRespectTheFormat() throws IOException {
        for (Path p : files(ASSETS.resolve("models/block"), ".json")) {
            Map<String, Object> model = Json.object(Json.parse(Files.readString(p)));
            for (Object o : (List<?>) model.getOrDefault("elements", List.of())) {
                Map<String, Object> element = Json.object(o);
                List<?> from = (List<?>) element.get("from");
                List<?> to = (List<?>) element.get("to");
                for (int i = 0; i < 3; i++) {
                    double a = ((Number) from.get(i)).doubleValue();
                    double b = ((Number) to.get(i)).doubleValue();
                    assertTrue(a >= -16.0 && b <= 32.0 && a < b, p + " " + from + " " + to);
                }
                if (element.containsKey("rotation")) {
                    double angle = ((Number) Json.object(element.get("rotation")).get("angle")).doubleValue();
                    assertTrue(Math.abs(angle) == 22.5 || Math.abs(angle) == 45.0, p + " " + angle);
                }
            }
        }
    }

    /** Nada aparece como o cubo roxo e preto. */
    @Test
    void everyModelAndTextureExists() throws IOException {
        List<Path> users = new ArrayList<>(files(ASSETS.resolve("models"), ".json"));
        users.addAll(files(ASSETS.resolve("blockstates"), ".json"));
        Set<String> missing = new TreeSet<>();
        for (Path p : users) {
            for (Matcher m = OWN_REFERENCE.matcher(Files.readString(p)); m.find(); ) {
                if (!Files.exists(ASSETS.resolve("textures/" + m.group(1) + ".png")) && !Files.exists(ASSETS.resolve("models/" + m.group(1) + ".json"))) {
                    missing.add(p.getFileName() + " -> " + m.group(1));
                }
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void everyBlockHasModelDropNameAndTool() throws IOException {
        Map<String, Object> names = language("pt_br");
        Path tools = Path.of("src/main/resources/data/minecraft/tags/block/mineable");
        String mineable = Files.readString(tools.resolve("pickaxe.json")) + Files.readString(tools.resolve("axe.json"));
        Set<String> blocks = names(ASSETS.resolve("blockstates"));
        assertTrue(blocks.size() > 40);
        for (String b : blocks) {
            assertTrue(Files.exists(ASSETS.resolve("models/item/" + b + ".json")), b + " sem modelo na mao");
            assertTrue(Files.exists(DATA.resolve("loot_table/blocks/" + b + ".json")), b + " nao cai ao quebrar");
            assertTrue(names.containsKey("block.mechanica." + b), b + " sem nome");
            assertTrue(mineable.contains("\"mechanica:" + b + "\""), b + " sem ferramenta");
        }
    }

    /** As duas linguas tem os mesmos textos, com os mesmos espacos para numeros e nomes. */
    @Test
    void languagesMatch() throws IOException {
        Map<String, Object> pt = language("pt_br");
        Map<String, Object> en = language("en_us");
        assertEquals(pt.keySet(), en.keySet());
        pt.forEach((key, text) -> {
            assertFalse(text.toString().isBlank(), key);
            assertEquals(placeholders(text), placeholders(en.get(key)), key);
        });
    }

    /** Toda opcao tem nome na tela de configuracao e e usada em algum lugar: nenhuma so de enfeite. */
    @Test
    void everyOptionIsNamedAndUsed() throws IOException {
        Map<String, Object> pt = language("pt_br");
        StringBuilder code = new StringBuilder();
        for (Path p : files(CODE, ".java")) {
            code.append(Files.readString(p));
        }
        for (String file : List.of("config/ServerConfig.java", "config/CommonConfig.java", "client/ClientConfig.java")) {
            String text = Files.readString(CODE.resolve(file));
            for (Matcher m = CONFIG_KEY.matcher(text); m.find(); ) {
                assertTrue(pt.containsKey("mechanica.configuration." + m.group(1)), file + ": " + m.group(1));
            }
            for (Matcher m = Pattern.compile("ModConfigSpec\\.\\w+(?:<\\w+>)? (\\w+) = BUILDER").matcher(text); m.find(); ) {
                assertTrue(Pattern.compile("\\b" + m.group(1) + "\\.get").matcher(code).find(), m.group(1) + " nao faz nada");
            }
        }
        for (String setting : List.of("tickBudgetMillis", "maxNetworkNodes", "machineAccess", "structureWeightPercent", "ambientTemperatureKelvin")) {
            assertTrue(code.toString().contains("." + setting + "()"), setting + " nao faz nada");
        }
    }
}
