package com.mechanica.automation.program;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Uma linha do programa dividida em pedacos. */
final class LineReader {
    // virgula entre algarismos e decimal; nas outras, separa acoes
    private static final Pattern TOKEN = Pattern.compile("\\s*(-?\\d+(?:[.,]\\d+)?|[a-z_][a-z0-9_]*|>=|<=|!=|[-.,:()=<>]|\\S)");

    private final int line;
    private final List<String> tokens = new ArrayList<>();
    private int next;

    /** @param text ja normalizado; o que vem depois de # e comentario */
    LineReader(int line, String text) {
        this.line = line;
        int comment = text.indexOf('#');
        Matcher m = TOKEN.matcher(comment < 0 ? text : text.substring(0, comment));
        while (m.find()) {
            tokens.add(m.group(1));
        }
    }

    int line() {
        return line;
    }

    boolean atEnd() {
        return next >= tokens.size();
    }

    /** Proximo pedaco, sem avancar; vazio no fim da linha. */
    String peek() {
        return atEnd() ? "" : tokens.get(next);
    }

    String take() {
        String t = peek();
        next++;
        return t;
    }

    boolean accept(String token) {
        if (!peek().equals(token)) {
            return false;
        }
        next++;
        return true;
    }

    boolean accept(Vocabulary.Word word) {
        if (Vocabulary.word(peek()) != word) {
            return false;
        }
        next++;
        return true;
    }

    void expect(String token) throws ProgramException {
        if (!accept(token)) {
            throw unexpected();
        }
    }

    ProgramException unexpected() {
        return error(ProgramException.Kind.UNEXPECTED, peek());
    }

    ProgramException error(ProgramException.Kind kind, String detail) {
        return new ProgramException(kind, line, detail);
    }
}
