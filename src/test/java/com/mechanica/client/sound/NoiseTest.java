package com.mechanica.client.sound;

import static org.junit.jupiter.api.Assertions.*;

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

class NoiseTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/mechanica");

    private static VoicePicker.Source source(Object key, Noise noise, double rate, double distance) {
        return new VoicePicker.Source(key, noise, 0.0, 0.0, 0.0, rate, distance);
    }

    private static String index() throws IOException {
        return Files.readString(ASSETS.resolve("sounds.json"));
    }

    @Test
    void whatStandsStillIsSilent() {
        for (Noise n : Noise.values()) {
            assertEquals(0.0, n.volume(0.0), n.id());
            assertEquals(0.0, n.volume(Double.NaN), n.id());
            assertTrue(n.volume(1.0e9) <= 1.0, n.id());
        }
    }

    /** Mais depressa = mais alto e mais agudo, sem passar do que o jogo toca. */
    @Test
    void fasterIsLouderAndHigher() {
        for (Noise n : Noise.values()) {
            double volume = 0.0;
            double pitch = 0.0;
            for (double rate = 0.01; rate < 300.0; rate *= 1.5) {
                assertTrue(n.volume(rate) >= volume && n.pitch(rate) >= pitch, n.id());
                assertEquals(n.volume(rate), n.volume(-rate), n.id());
                volume = n.volume(rate);
                pitch = n.pitch(rate);
                assertTrue(pitch >= 0.5 && pitch <= 2.0, n.id());
            }
        }
    }

    @Test
    void everyFileIsListedAndEveryEntryHasFileSubtitleAndRange() throws IOException {
        String json = index();
        Set<String> listed = new TreeSet<>();
        Matcher files = Pattern.compile("\"name\": \"mechanica:(\\w+)\"").matcher(json);
        while (files.find()) {
            listed.add(files.group(1));
        }
        Set<String> made = new TreeSet<>();
        try (Stream<Path> all = Files.list(ASSETS.resolve("sounds"))) {
            all.forEach(p -> made.add(p.getFileName().toString().replace(".ogg", "")));
        }
        assertEquals(made, listed);
        for (Noise n : Noise.values()) {
            assertTrue(Pattern.compile("\"" + n.id() + "\": \\{[^\\]]*\"attenuation_distance\": " + n.range() + "\\s").matcher(json).find(), n.id());
        }
        for (String lang : List.of("pt_br", "en_us")) {
            String text = Files.readString(ASSETS.resolve("lang/" + lang + ".json"));
            Matcher subtitles = Pattern.compile("\"subtitle\": (\"[\\w.]+\")").matcher(json);
            while (subtitles.find()) {
                assertTrue(text.contains(subtitles.group(1)), lang + " " + subtitles.group(1));
            }
        }
    }

    @Test
    void noisyBlocksExist() {
        MachineNoises.blocks().forEach(b -> assertTrue(Files.exists(ASSETS.resolve("blockstates/" + b + ".json")), b));
    }

    /** Uma fabrica com mil engrenagens usa so algumas vozes: as mais perto. */
    @Test
    void onlyTheNearestAreHeard() {
        List<VoicePicker.Source> many = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            many.add(source(i, Noise.GEARS, 20.0, 1.0 + i * 0.01));
        }
        many.add(source("longe", Noise.PUMP, 20.0, Noise.PUMP.range() + 1.0));
        many.add(source("parada", Noise.PUMP, 0.0, 1.0));
        List<VoicePicker.Source> heard = VoicePicker.pick(many, Set.of());
        assertEquals(List.of(0, 1, 2), heard.stream().map(VoicePicker.Source::key).toList());
    }

    /** Quem ja toca so perde o lugar para quem esta bem mais perto. */
    @Test
    void voicesDoNotFlicker() {
        List<VoicePicker.Source> two = List.of(source("a", Noise.TURBINE, 20.0, 10.0), source("b", Noise.TURBINE, 20.0, 9.5), source("c", Noise.TURBINE, 20.0, 9.0));
        assertTrue(VoicePicker.pick(two, Set.of("a")).stream().anyMatch(s -> s.key().equals("a")));
        List<VoicePicker.Source> closer = List.of(source("a", Noise.TURBINE, 20.0, 10.0), source("b", Noise.TURBINE, 20.0, 2.0), source("c", Noise.TURBINE, 20.0, 3.0));
        assertTrue(VoicePicker.pick(closer, Set.of("a")).stream().noneMatch(s -> s.key().equals("a")));
    }

    /** Todos os sons continuos ao mesmo tempo cabem com folga nos canais do jogo. */
    @Test
    void allVoicesFitTheGame() {
        assertTrue(Stream.of(Noise.values()).mapToInt(Noise::voices).sum() <= 60);
    }
}
