package com.mechanica.electrical.generator;

/**
 * Solucao de um grupo gerador em regime permanente. Balanco:
 * {@code motorShaftPower·eta_caixa = generatorShaftPower = EMF·I + frictionPower};
 * {@code EMF·I = loadPower + armatureLoss + lineLoss}.
 *
 * @param demandMet falso se uma carga de potencia constante pede mais do que o circuito entrega (colapso)
 */
public record PlantSolution(
        GeneratorStatus status,
        boolean running,
        double motorOmega,
        double generatorOmega,
        double motorShaftPowerWatts,
        double generatorShaftPowerWatts,
        double gearboxLossWatts,
        double frictionPowerWatts,
        double currentAmperes,
        double emfVolts,
        double loadVoltageVolts,
        double loadPowerWatts,
        double armatureLossWatts,
        double lineLossWatts,
        boolean demandMet) {

    /** Potencia eletrica total / potencia no eixo do motor. */
    public double overallEfficiency() {
        return motorShaftPowerWatts > 0.0 ? loadPowerWatts / motorShaftPowerWatts : 0.0;
    }

    public static PlantSolution atRest(GeneratorStatus status) {
        return new PlantSolution(status, false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, true);
    }
}
