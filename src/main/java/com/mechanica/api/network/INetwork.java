package com.mechanica.api.network;

/** Visao somente-leitura de uma rede conectada. */
public interface INetwork {
    NetworkDomain domain();

    int nodeCount();

    /**
     * Contador monotonico incrementado a cada mudanca de topologia (no adicionado/removido/ligacao
     * alterada). Permite que solvers e caches recalculem SOMENTE quando houver mudanca.
     */
    long topologyVersion();
}
