package com.mechanica.data;

/** Dados persistidos ausentes, invalidos, corrompidos ou de versao desconhecida. Excecao verificada de proposito. */
public class DataCorruptionException extends Exception {
    private static final long serialVersionUID = 1L;

    public DataCorruptionException(String message) {
        super(message);
    }

    public DataCorruptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
