package com.mechanica.integration;

/**
 * Integracao OPCIONAL com outro mod. A implementacao e sua cadeia de chamadas so devem referenciar
 * classes do mod alvo DENTRO de {@link #initialize()}, que so roda se o mod estiver presente
 * (evita NoClassDefFoundError). O Mechanica nunca depende obrigatoriamente de outro mod.
 */
public interface OptionalIntegration {
    /** Id do mod alvo (ex.: "jei"). Uma integracao por mod. */
    String modId();

    void initialize() throws Exception;
}
