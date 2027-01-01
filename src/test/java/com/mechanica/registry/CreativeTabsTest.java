package com.mechanica.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Cada pagina do catalogo (menos a decoracao, que tem aba propria) esta em exatamente uma aba. */
class CreativeTabsTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mechanica");

    @Test
    void everyCataloguedItemIsInOneTab() throws IOException {
        String tabs = Files.readString(ASSETS.resolve("creative_tabs.json"));
        List<String> listed = new ArrayList<>();
        Matcher m = Pattern.compile("\"(mechanica:[a-z0-9_]+)\"").matcher(tabs.replaceAll("\"icon\": \"[^\"]+\"", ""));
        while (m.find()) {
            listed.add(m.group(1));
        }
        Set<String> unique = new TreeSet<>(listed);
        assertEquals(unique.size(), listed.size(), "item em duas abas");
        Set<String> pages = new TreeSet<>();
        try (Stream<Path> files = Files.list(ASSETS.resolve("catalog"))) {
            for (Path f : files.toList()) {
                String json = Files.readString(f);
                if (!json.matches("(?s).*\"stage\":\\s*9[,\\s].*")) {
                    pages.add("mechanica:" + f.getFileName().toString().replace(".json", ""));
                }
            }
        }
        assertEquals(pages, unique);
        assertTrue(tabs.contains("\"id\": \"exoarmor\""));
    }
}
