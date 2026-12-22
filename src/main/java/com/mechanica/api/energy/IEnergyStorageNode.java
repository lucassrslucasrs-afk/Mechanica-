package com.mechanica.api.energy;

/** Armazenamento: age como fonte e como consumidor. Invariante: 0 <= stored <= capacity. */
public interface IEnergyStorageNode extends IEnergySource, IEnergyConsumer {
    double capacityJoules();

    double storedJoules();
}
