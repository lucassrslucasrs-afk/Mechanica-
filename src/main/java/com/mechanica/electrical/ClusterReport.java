package com.mechanica.electrical;

/**
 * Balanco de um agrupamento. Conservacao: {@code generatedWatts = servedWatts + cableLossWatts + sourceLossWatts}.
 *
 * @param servedFraction fracao atendida das cargas de potencia constante (1 = tudo atendido)
 */
public record ClusterReport(
        ElectricalStatus status,
        double generatedWatts,
        double servedWatts,
        double demandWatts,
        double cableLossWatts,
        double sourceLossWatts,
        double servedFraction) {
    public static ClusterReport dead(double demandWatts) {
        return new ClusterReport(ElectricalStatus.DEAD, 0, 0, demandWatts, 0, 0, 0);
    }

    /** Eficiencia da distribuicao: potencia servida / potencia gerada (0 se nada e gerado). */
    public double efficiency() {
        return generatedWatts > 0.0 ? servedWatts / generatedWatts : 0.0;
    }
}
