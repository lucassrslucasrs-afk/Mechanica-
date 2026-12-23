package com.mechanica.automation.program;

/** Programa recusado, com a linha e o trecho para o jogador corrigir. */
public final class ProgramException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Kind {
        EMPTY, TOO_LONG, UNEXPECTED, UNKNOWN_SIDE, UNKNOWN_READING, UNKNOWN_STATE, REPEATED_STATE, RESERVED_NAME, SIDE_IN_AND_OUT, TOO_DEEP
    }

    private final Kind kind;
    private final int line;
    private final String detail;

    ProgramException(Kind kind, int line, String detail) {
        super(kind + " na linha " + line + ": " + detail);
        this.kind = kind;
        this.line = line;
        this.detail = detail;
    }

    public Kind kind() {
        return kind;
    }

    /** A partir de 1. */
    public int line() {
        return line;
    }

    public String detail() {
        return detail;
    }
}
