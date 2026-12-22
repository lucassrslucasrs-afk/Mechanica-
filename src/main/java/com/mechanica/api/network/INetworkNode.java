package com.mechanica.api.network;

/** No pertencente a uma rede de um unico dominio. */
public interface INetworkNode extends IConnectable {
    NetworkDomain domain();
}
