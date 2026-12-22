package com.mechanica.materials;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Referencia textual a um item ("minecraft:iron_ingot") ou tag de itens ("#minecraft:logs") que
 * representa um material no jogo. Parsing puro; a resolucao para itens reais ocorre no lado Minecraft.
 */
public record SourceRef(boolean tag, String namespace, String path) {
    private static final Pattern FORMAT = Pattern.compile("(#?)([a-z0-9_.-]+):([a-z0-9_./-]+)");

    public static Optional<SourceRef> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        Matcher m = FORMAT.matcher(text);
        if (!m.matches()) {
            return Optional.empty();
        }
        return Optional.of(new SourceRef(!m.group(1).isEmpty(), m.group(2), m.group(3)));
    }

    @Override
    public String toString() {
        return (tag ? "#" : "") + namespace + ":" + path;
    }
}
