package com.mechanica.core.system;

import java.util.Set;

/**
 * Contrato de um subsistema do Mechanica (materiais, redes mecanicas, etc.).
 *
 * <p>Regras: o id e unico e estavel; dependencias referenciam ids de outros sistemas;
 * {@link #initialize()} roda apos o registro de conteudo (fase de common setup) e nao deve
 * registrar blocos/itens (isso pertence aos DeferredRegister, ligados no construtor do mod).
 */
public interface MechanicaSystem {
    /** Identificador unico e estavel, p.ex. "mechanica:materials". */
    String id();

    /** Ids dos sistemas que precisam estar inicializados antes deste. */
    default Set<String> dependencies() {
        return Set.of();
    }

    /** Indica se o sistema deve rodar no ambiente dado. */
    default boolean appliesTo(Environment environment) {
        return true;
    }

    /** Inicializacao. Excecoes sao isoladas pelo {@link SystemRegistry}. */
    void initialize() throws Exception;
}
