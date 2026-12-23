package com.mechanica.data.backup;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.GZIPInputStream;

/**
 * Guarda a ultima copia boa de um arquivo comprimido do mundo. Se o arquivo se estragar (queda de energia, disco cheio), o
 * jogo comecaria um vazio no lugar; aqui a copia volta antes disso, e o estragado e guardado a parte.
 */
public final class FileGuard {
    private static final String BACKUP = ".bak";
    private static final String TEMPORARY = ".tmp";
    private static final String BROKEN = ".corrupted";
    private static final int BUFFER = 1 << 16;

    /** O que {@link #prepare} encontrou. */
    public enum Outcome {
        /** Ainda nao existe, e nunca existiu. */
        ABSENT,
        INTACT,
        /** Estava estragado ou sumiu: a copia voltou. */
        RESTORED,
        /** Estragado e sem copia boa: guardado a parte para recuperacao manual. */
        LOST
    }

    private FileGuard() {}

    /** Chamar antes de o jogo ler o arquivo. */
    public static Outcome prepare(Path file) throws IOException {
        Path backup = sibling(file, BACKUP);
        boolean exists = Files.exists(file);
        if (exists && readable(file)) {
            backup(file);
            return Outcome.INTACT;
        }
        if (exists) {
            Files.move(file, free(file));
        }
        if (readable(backup)) {
            replace(backup, file);
            return Outcome.RESTORED;
        }
        return exists ? Outcome.LOST : Outcome.ABSENT;
    }

    /** Atualiza a copia; um arquivo estragado nunca a substitui. Falso se nao copiou. */
    public static boolean backup(Path file) throws IOException {
        if (!readable(file)) {
            return false;
        }
        replace(file, sibling(file, BACKUP));
        return true;
    }

    /** Copia ao lado e so entao troca: uma queda no meio deixa o destino como estava. */
    private static void replace(Path from, Path to) throws IOException {
        Path temporary = sibling(to, TEMPORARY);
        Files.copy(from, temporary, StandardCopyOption.REPLACE_EXISTING);
        Files.move(temporary, to, StandardCopyOption.REPLACE_EXISTING);
    }

    /** O formato tem soma de verificacao no fim: ler ate la prova que esta inteiro. */
    private static boolean readable(Path file) {
        if (!Files.isRegularFile(file)) {
            return false;
        }
        try (InputStream in = new GZIPInputStream(Files.newInputStream(file), BUFFER)) {
            return in.transferTo(OutputStream.nullOutputStream()) > 0L;
        } catch (IOException e) {
            return false;
        }
    }

    private static Path free(Path file) {
        int n = 1;
        while (Files.exists(sibling(file, BROKEN + n))) {
            n++;
        }
        return sibling(file, BROKEN + n);
    }

    private static Path sibling(Path file, String suffix) {
        return file.resolveSibling(file.getFileName() + suffix);
    }
}
