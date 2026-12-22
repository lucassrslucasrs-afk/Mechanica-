package com.mechanica.electrical;

/**
 * Estado de um no.
 *
 * @param voltageVolts tensao em relacao a terra comum (V)
 * @param sourceCurrentAmperes corrente que a fonte do no injeta na rede (A; negativa se absorve)
 * @param sourcePowerWatts E·I da fonte (W)
 * @param loadCurrentAmperes corrente da carga do no (A)
 * @param loadPowerWatts potencia efetivamente entregue a carga (W)
 * @param loadDemandWatts potencia que a carga gostaria de receber (W)
 */
public record NodeElectricalState(
        double voltageVolts,
        double sourceCurrentAmperes,
        double sourcePowerWatts,
        double loadCurrentAmperes,
        double loadPowerWatts,
        double loadDemandWatts,
        ElectricalStatus status) {
    public static NodeElectricalState dead(double loadDemandWatts) {
        return new NodeElectricalState(0, 0, 0, 0, 0, loadDemandWatts, ElectricalStatus.DEAD);
    }
}
