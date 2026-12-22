package com.mechanica.fluid;

import com.mechanica.thermal.transfer.HeatTransferMath;
import com.mechanica.thermal.transfer.ThermalNetwork;

/** Troca de calor entre um corpo da rede termica (parede, serpentina) e o conteudo de um reservatorio. */
public final class FluidHeatExchange {
    private FluidHeatExchange() {}

    /**
     * Solucao exata dos dois corpos durante {@code seconds}, sem as demais trocas. A energia que sai de um entra no
     * outro.
     *
     * @param uaWPerK condutancia de contato (W/K)
     * @return calor que passou do corpo para o fluido (J; negativo = do fluido para o corpo)
     */
    public static double exchange(ThermalNetwork heat, int bodyId, FluidNetwork fluids, int nodeId, double uaWPerK,
                                  double seconds) {
        FluidChecks.nonNegative(uaWPerK, "uaWPerK");
        FluidChecks.nonNegative(seconds, "seconds");
        double body = heat.heatCapacity(bodyId);
        double fluid = fluids.heatCapacity(nodeId);
        if (fluid == 0.0) {
            return 0.0; // reservatorio vazio
        }
        double joules = HeatTransferMath.twoBodyExchange(body, heat.temperature(bodyId), fluid,
                fluids.contents(nodeId).kelvin(), uaWPerK, seconds);
        if (joules != 0.0) {
            heat.addHeat(bodyId, -joules);
            fluids.addHeat(nodeId, joules);
        }
        return joules;
    }
}
