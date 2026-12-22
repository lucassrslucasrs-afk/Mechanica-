package com.mechanica.api.energy;

/**
 * Consumidor de energia. Contrato analogo a {@link IEnergySource}: {@code insertEnergy} retorna a
 * energia efetivamente aceita, em [0, joules]; {@code simulate} nao altera o estado.
 */
public interface IEnergyConsumer {
    EnergyType energyType();

    /** Potencia que o consumidor gostaria de receber agora (W); 0 se nao precisa de energia. */
    double demandPowerWatts();

    double insertEnergy(double joules, boolean simulate);
}
