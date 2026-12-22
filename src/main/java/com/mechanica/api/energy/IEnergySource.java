package com.mechanica.api.energy;

/**
 * Fonte de energia. Valores em joules (J) e watts (W). Contrato:
 * <ul>
 *   <li>{@code extractEnergy} retorna a energia efetivamente retirada, em [0, joules];</li>
 *   <li>com {@code simulate == true} o estado NAO muda;</li>
 *   <li>argumento negativo ou nao finito lanca {@link IllegalArgumentException};</li>
 *   <li>nao e permitido produzir energia sem fonte correspondente (conservacao).</li>
 * </ul>
 * O limite de POTENCIA ({@link #maxOutputPowerWatts()}) e aplicado pelo chamador, que conhece o
 * intervalo de tempo (E = P * t).
 */
public interface IEnergySource {
    EnergyType energyType();

    double maxOutputPowerWatts();

    double extractEnergy(double joules, boolean simulate);
}
