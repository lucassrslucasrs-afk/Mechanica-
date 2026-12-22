package com.mechanica.api.network;

/** Elemento que pode se ligar a vizinhos em uma face, para um dominio. */
public interface IConnectable {
    boolean canConnect(Face face, NetworkDomain domain);
}
