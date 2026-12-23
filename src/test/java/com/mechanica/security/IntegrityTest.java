package com.mechanica.security;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.backup.FileGuard;
import com.mechanica.data.backup.FileGuard.Outcome;
import com.mechanica.network.RequestLimiter;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;

/** Pedidos em excesso e arquivos estragados. */
class IntegrityTest {
    // ---------- pedidos ----------

    @Test
    void normalUseIsNeverLimited() {
        RequestLimiter screens = new RequestLimiter(20, 5.0, 0);
        for (long t = 0; t < 600_000; t += 500) { // uma tela aberta por dez minutos, com um clique por segundo
            assertTrue(screens.allow(t));
            if (t % 1000 == 0) {
                assertTrue(screens.allow(t + 100));
            }
        }
        RequestLimiter keys = new RequestLimiter(40, 20.0, 0);
        for (long t = 0; t < 60_000; t += 50) { // teclas mudando a cada tick
            assertTrue(keys.allow(t));
        }
    }

    @Test
    void floodIsIgnoredAndRecovers() {
        RequestLimiter l = new RequestLimiter(20, 5.0, 0);
        int passed = 0;
        for (int i = 0; i < 100_000; i++) { // dez segundos de enchente
            passed += l.allow(i / 10) ? 1 : 0;
        }
        assertTrue(passed <= 20 + 5 * 10 && passed >= 60, "" + passed);
        assertFalse(l.allow(5)); // relogio para tras nao da fichas
        assertTrue(l.allow(20_000));
        assertThrows(IllegalArgumentException.class, () -> new RequestLimiter(0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new RequestLimiter(1, Double.NaN, 0));
    }

    // ---------- arquivos ----------

    private interface Body {
        void run(Path folder) throws IOException;
    }

    private static void inFolder(Body body) throws IOException {
        Path folder = Files.createTempDirectory("mechanica");
        try {
            body.run(folder);
        } finally {
            try (Stream<Path> all = Files.walk(folder)) {
                for (Path p : all.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(p);
                }
            }
        }
    }

    private static void write(Path file, String text) throws IOException {
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(file))) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String read(Path file) throws IOException {
        try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(file))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void newWorldHasNothingToGuard() throws IOException {
        inFolder(folder -> {
            assertEquals(Outcome.ABSENT, FileGuard.prepare(folder.resolve("data.dat")));
            assertEquals(List.of(), names(folder));
        });
    }

    /** Cortado ou com um byte trocado em qualquer ponto: a copia volta e o estragado fica guardado. */
    @Test
    void anyDamageIsDetectedAndRepaired() throws IOException {
        Random random = new Random(57);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 3000; i++) {
            text.append(random.nextInt());
        }
        String good = text.toString();
        inFolder(folder -> {
            Path file = folder.resolve("data.dat");
            write(file, good);
            assertEquals(Outcome.INTACT, FileGuard.prepare(file));
            byte[] whole = Files.readAllBytes(file);
            for (int i = 0; i < 200; i++) {
                byte[] bad;
                if (i % 2 == 0) {
                    bad = Arrays.copyOf(whole, random.nextInt(whole.length));
                } else {
                    bad = whole.clone();
                    bad[10 + random.nextInt(bad.length - 10)] ^= (byte) (1 << random.nextInt(8)); // depois do cabecalho
                }
                Files.write(file, bad);
                assertFalse(FileGuard.backup(file)); // o estragado nunca vira copia
                assertEquals(Outcome.RESTORED, FileGuard.prepare(file), "caso " + i);
                assertEquals(good, read(file));
                Path kept = folder.resolve("data.dat.corrupted1");
                assertTrue(Arrays.equals(bad, Files.readAllBytes(kept)));
                Files.delete(kept);
            }
        });
    }

    @Test
    void withoutACopyTheBrokenFileIsKept() throws IOException {
        inFolder(folder -> {
            Path file = folder.resolve("data.dat");
            for (int i = 1; i <= 3; i++) {
                Files.write(file, new byte[] {1, 2, 3, (byte) i});
                assertEquals(Outcome.LOST, FileGuard.prepare(file));
            }
            assertEquals(List.of("data.dat.corrupted1", "data.dat.corrupted2", "data.dat.corrupted3"), names(folder));
        });
    }

    /** O arquivo sumiu, e a copia acompanha a ultima versao boa. */
    @Test
    void theCopyFollowsTheFile() throws IOException {
        inFolder(folder -> {
            Path file = folder.resolve("data.dat");
            write(file, "um");
            assertTrue(FileGuard.backup(file));
            write(file, "dois");
            assertTrue(FileGuard.backup(file));
            Files.delete(file);
            assertEquals(Outcome.RESTORED, FileGuard.prepare(file));
            assertEquals("dois", read(file));
            assertEquals(List.of("data.dat", "data.dat.bak"), names(folder));
        });
    }
}
